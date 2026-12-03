package stockflow.benchmark;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.ProductHashTable;
import stockflow.members.m2.PriceAVLTree;
import stockflow.members.m4.StockMinHeap;
import stockflow.shared.ApiException;
import stockflow.shared.DataGenerator;
import stockflow.shared.Product;

/**
 * Real JVM-warmed benchmark runner comparing custom DSA structures against naive baselines.
 * Measures only core algorithm execution with System.nanoTime() (excludes HTTP/JSON/CSV I/O).
 * Separates buildTimeMs, query/operation time (dsaMeanMs vs baselineMeanMs), and updateTimeMs.
 */
public class BenchmarkService {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private final List<Map<String, Object>> history = new ArrayList<>();

    public synchronized List<Map<String, Object>> getHistory() {
        return new ArrayList<>(history);
    }

    public List<Map<String, Object>> run(
            String operation, List<Product> baseProducts, List<Integer> sizes, int iterations, boolean warmup) {
        if (operation == null || operation.isBlank()) {
            throw new ApiException(400, "Thiếu tên phép đo benchmark.");
        }
        if (sizes == null || sizes.isEmpty()) {
            throw new ApiException(400, "Danh sách kích thước dữ liệu không được rỗng.");
        }
        if (iterations < 1 || iterations > 2000) {
            throw new ApiException(400, "Số lần lặp phải nằm trong khoảng 1..2000.");
        }

        List<Map<String, Object>> results = new ArrayList<>();
        for (int size : sizes) {
            if (size < 10 || size > 200_000) {
                throw new ApiException(400, "Kích thước dữ liệu phải nằm trong khoảng 10..200000: " + size);
            }
            List<Product> dataset = prepareDataset(baseProducts, size);
            Map<String, Object> point = switch (operation) {
                case "hash_lookup" -> measureHashLookup(dataset, iterations, warmup);
                case "avl_range" -> measureAvlRange(dataset, iterations, warmup);
                case "heap_peek" -> measureHeapPeek(dataset, iterations, warmup);
                case "heap_topk" -> measureHeapTopK(dataset, iterations, warmup);
                default -> throw new ApiException(400, "Phép đo benchmark không hỗ trợ: " + operation);
            };
            results.add(point);
            synchronized (this) {
                history.add(point);
                if (history.size() > 200) {
                    history.remove(0);
                }
            }
        }
        return results;
    }

    private List<Product> prepareDataset(List<Product> baseProducts, int targetSize) {
        if (baseProducts != null && baseProducts.size() >= targetSize) {
            List<Product> slice = new ArrayList<>(targetSize);
            for (int i = 0; i < targetSize; i++) {
                slice.add(baseProducts.get(i).copy());
            }
            return slice;
        }
        return DataGenerator.generateSyntheticProducts(targetSize, 20260909L);
    }

    private Map<String, Object> measureHashLookup(List<Product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        // Measure build time
        long buildStart = System.nanoTime();
        ProductHashTable table = new ProductHashTable();
        for (Product p : dataset) {
            table.put(p);
        }
        double buildMs = (System.nanoTime() - buildStart) / 1_000_000.0;

        // Deterministic probe keys distributed across the dataset (including last item)
        int probeCount = Math.min(20, n);
        String[] probeSkus = new String[probeCount];
        for (int i = 0; i < probeCount; i++) {
            int idx = (int) ((long) i * (n - 1) / Math.max(1, probeCount - 1));
            probeSkus[i] = dataset.get(idx).getSku();
        }

        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 5; w++) {
                for (String sku : probeSkus) {
                    Product p = table.get(sku);
                    if (p != null) checksum += p.getPrice();
                    Product b = linearSearchBySku(dataset, sku);
                    if (b != null) checksum += b.getPrice();
                }
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];

        for (int it = 0; it < iterations; it++) {
            String target = probeSkus[it % probeCount];

            long s1 = System.nanoTime();
            Product found = table.get(target);
            long e1 = System.nanoTime();
            if (found != null) checksum += found.getStock();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;

            long s2 = System.nanoTime();
            Product baseFound = linearSearchBySku(dataset, target);
            long e2 = System.nanoTime();
            if (baseFound != null) checksum += baseFound.getStock();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        // Measure update (put existing key)
        Product sample = dataset.get(n / 2);
        long uStart = System.nanoTime();
        table.put(sample);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return buildPoint(
                "hash_lookup", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(1) trung bình", "O(n)", checksum);
    }

    private Map<String, Object> measureAvlRange(List<Product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        long buildStart = System.nanoTime();
        PriceAVLTree avl = new PriceAVLTree();
        for (Product p : dataset) {
            avl.insert(p);
        }
        double buildMs = (System.nanoTime() - buildStart) / 1_000_000.0;

        // Narrow ~5% price band for realistic range query
        long minPrice = 500_000L;
        long maxPrice = 950_000L;

        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 3; w++) {
                checksum += avl.rangeSearch(minPrice, maxPrice).products.size();
                checksum += linearRangeAndMergeSort(dataset, minPrice, maxPrice).size();
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];

        for (int it = 0; it < iterations; it++) {
            long s1 = System.nanoTime();
            List<Product> r1 = avl.rangeSearch(minPrice, maxPrice).products;
            long e1 = System.nanoTime();
            checksum += r1.size();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;

            long s2 = System.nanoTime();
            List<Product> r2 = linearRangeAndMergeSort(dataset, minPrice, maxPrice);
            long e2 = System.nanoTime();
            checksum += r2.size();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        // Measure price update in AVL
        Product target = dataset.get(n / 2);
        long oldPrice = target.getPrice();
        long uStart = System.nanoTime();
        avl.updatePrice(target, oldPrice, oldPrice + 5_000L);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return buildPoint(
                "avl_range", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(log n + k)", "O(n + k log k)", checksum);
    }

    private Map<String, Object> measureHeapPeek(List<Product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        long buildStart = System.nanoTime();
        StockMinHeap heap = new StockMinHeap(n);
        for (Product p : dataset) {
            heap.insert(p);
        }
        double buildMs = (System.nanoTime() - buildStart) / 1_000_000.0;

        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 5; w++) {
                Product p1 = heap.peek();
                Product p2 = linearFindMinStock(dataset);
                if (p1 != null) checksum += p1.getStock();
                if (p2 != null) checksum += p2.getStock();
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];

        for (int it = 0; it < iterations; it++) {
            long s1 = System.nanoTime();
            Product p1 = heap.peek();
            long e1 = System.nanoTime();
            if (p1 != null) checksum += p1.getStock();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;

            long s2 = System.nanoTime();
            Product p2 = linearFindMinStock(dataset);
            long e2 = System.nanoTime();
            if (p2 != null) checksum += p2.getStock();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        Product target = dataset.get(n / 2);
        target.setStock(target.getStock() + 1);
        long uStart = System.nanoTime();
        heap.update(target);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return buildPoint(
                "heap_peek", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(1)", "O(n)", checksum);
    }

    private Map<String, Object> measureHeapTopK(List<Product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        int k = Math.min(10, n);
        long buildStart = System.nanoTime();
        StockMinHeap heap = new StockMinHeap(n);
        for (Product p : dataset) {
            heap.insert(p);
        }
        double buildMs = (System.nanoTime() - buildStart) / 1_000_000.0;

        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 3; w++) {
                checksum += heap.getTopK(k).size();
                checksum += sortAndTakeTopK(dataset, k).size();
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];

        for (int it = 0; it < iterations; it++) {
            long s1 = System.nanoTime();
            List<Product> r1 = heap.getTopK(k);
            long e1 = System.nanoTime();
            checksum += r1.size();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;

            long s2 = System.nanoTime();
            List<Product> r2 = sortAndTakeTopK(dataset, k);
            long e2 = System.nanoTime();
            checksum += r2.size();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        Product target = dataset.get(n / 2);
        target.setStock(Math.max(0, target.getStock() - 1));
        long uStart = System.nanoTime();
        heap.update(target);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return buildPoint(
                "heap_topk", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(k log k)", "O(n log n)", checksum);
    }

    // --- Baseline algorithms (Linear Search & custom Merge Sort) ---

    public static Product linearSearchBySku(List<Product> list, String sku) {
        String key = ProductHashTable.normalizeKey(sku);
        for (Product p : list) {
            if (p.getSku().equalsIgnoreCase(key)) {
                return p;
            }
        }
        return null;
    }

    public static Product linearFindMinStock(List<Product> list) {
        Product best = null;
        for (Product p : list) {
            if (best == null
                    || p.getStock() < best.getStock()
                    || (p.getStock() == best.getStock() && p.getSku().compareTo(best.getSku()) < 0)) {
                best = p;
            }
        }
        return best;
    }

    public static List<Product> linearRangeAndMergeSort(List<Product> list, long minPrice, long maxPrice) {
        List<Product> filtered = new ArrayList<>();
        for (Product p : list) {
            if (p.getPrice() >= minPrice && p.getPrice() <= maxPrice) {
                filtered.add(p);
            }
        }
        return mergeSort(filtered, Comparator.comparingLong(Product::getPrice).thenComparing(Product::getSku));
    }

    public static List<Product> sortAndTakeTopK(List<Product> list, int k) {
        List<Product> sorted = mergeSort(
                new ArrayList<>(list),
                Comparator.comparingInt(Product::getStock).thenComparing(Product::getSku));
        return sorted.subList(0, Math.min(k, sorted.size()));
    }

    /**
     * Stable Merge Sort retained specifically for reproducible baseline comparison.
     */
    public static List<Product> mergeSort(List<Product> input, Comparator<Product> comparator) {
        if (input.size() <= 1) {
            return input;
        }
        Product[] arr = input.toArray(new Product[0]);
        Product[] aux = new Product[arr.length];
        mergeSortRecursive(arr, aux, 0, arr.length - 1, comparator);
        List<Product> out = new ArrayList<>(arr.length);
        for (Product p : arr) {
            out.add(p);
        }
        return out;
    }

    private static void mergeSortRecursive(
            Product[] arr, Product[] aux, int left, int right, Comparator<Product> cmp) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSortRecursive(arr, aux, left, mid, cmp);
        mergeSortRecursive(arr, aux, mid + 1, right, cmp);
        int i = left;
        int j = mid + 1;
        int k = left;
        while (i <= mid && j <= right) {
            if (cmp.compare(arr[i], arr[j]) <= 0) {
                aux[k++] = arr[i++];
            } else {
                aux[k++] = arr[j++];
            }
        }
        while (i <= mid) aux[k++] = arr[i++];
        while (j <= right) aux[k++] = arr[j++];
        System.arraycopy(aux, left, arr, left, right - left + 1);
    }

    private Map<String, Object> buildPoint(
            String operation,
            int datasetSize,
            int iterations,
            double[] dsaSamples,
            double[] baseSamples,
            double buildMs,
            double updateMs,
            String dsaComplexity,
            String baselineComplexity,
            long checksum) {
        double dsaMean = mean(dsaSamples);
        double baseMean = mean(baseSamples);
        double median = percentile(dsaSamples, 0.50);
        double p95 = percentile(dsaSamples, 0.95);
        double speedup = dsaMean > 0 ? baseMean / dsaMean : 0.0;

        Map<String, Object> point = new LinkedHashMap<>();
        point.put("operation", operation);
        point.put("datasetSize", datasetSize);
        point.put("iterations", iterations);
        point.put("dsaMeanMs", round6(dsaMean));
        point.put("baselineMeanMs", round6(baseMean));
        point.put("medianMs", round6(median));
        point.put("p95Ms", round6(p95));
        point.put("buildTimeMs", round4(buildMs));
        point.put("updateTimeMs", round6(updateMs));
        point.put("speedup", round2(speedup));
        point.put("dsaComplexity", dsaComplexity);
        point.put("baselineComplexity", baselineComplexity);
        point.put("checksum", checksum);
        point.put("measuredAt", LocalDateTime.now().format(ISO_FORMAT));
        point.put("mode", "live");
        return point;
    }

    private static double mean(double[] arr) {
        double sum = 0.0;
        for (double v : arr) sum += v;
        return arr.length == 0 ? 0.0 : sum / arr.length;
    }

    private static double percentile(double[] arr, double p) {
        if (arr.length == 0) return 0.0;
        double[] copy = arr.clone();
        java.util.Arrays.sort(copy);
        int idx = Math.min(copy.length - 1, Math.max(0, (int) Math.floor(p * (copy.length - 1))));
        return copy[idx];
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10_000.0) / 10_000.0;
    }

    private static double round6(double v) {
        return Math.round(v * 1_000_000.0) / 1_000_000.0;
    }
}
