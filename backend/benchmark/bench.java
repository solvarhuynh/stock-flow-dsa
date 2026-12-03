package stockflow.benchmark;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.api_error;
import stockflow.shared.data;
import stockflow.shared.product;

public class bench {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private final List<Map<String, Object>> history = new ArrayList<>();

    public synchronized List<Map<String, Object>> getHistory() { return new ArrayList<>(history); }

    public List<Map<String, Object>> run(
            String operation, List<product> baseProducts, List<Integer> sizes, int iterations, boolean warmup) {
        if (operation == null || operation.isBlank()) {
            throw new api_error(400, "Thiếu tên phép đo benchmark.");
        }
        if (sizes == null || sizes.isEmpty()) {
            throw new api_error(400, "Danh sách kích thước dữ liệu không được rỗng.");
        }
        if (iterations < 1 || iterations > 2000) {
            throw new api_error(400, "Số lần lặp phải nằm trong khoảng 1..2000.");
        }

        List<Map<String, Object>> results = new ArrayList<>();
        for (int size : sizes) {
            if (size < 10 || size > 200_000) {
                throw new api_error(400, "Kích thước dữ liệu phải nằm trong khoảng 10..200000: " + size);
            }
            List<product> dataset = prepareDataset(baseProducts, size);
            Map<String, Object> point = switch (operation) {
                case "hash_lookup" -> search_bench.measureHashLookup(dataset, iterations, warmup);
                case "avl_range" -> search_bench.measureAvlRange(dataset, iterations, warmup);
                case "heap_peek" -> heap_bench.measureHeapPeek(dataset, iterations, warmup);
                case "heap_topk" -> heap_bench.measureHeapTopK(dataset, iterations, warmup);
                default -> throw new api_error(400, "Phép đo benchmark không hỗ trợ: " + operation);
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

    private List<product> prepareDataset(List<product> baseProducts, int targetSize) {
        if (baseProducts != null && baseProducts.size() >= targetSize) {
            List<product> slice = new ArrayList<>(targetSize);
            for (int i = 0; i < targetSize; i++) {
                slice.add(baseProducts.get(i).copy());
            }
            return slice;
        }
        return data.generateSyntheticProducts(targetSize, 20260909L);
    }

    public static void main(String[] args) throws Exception {
        data.ensureDefaultSamples();
        stockflow.members.m1.products.csv storage = new stockflow.members.m1.products.csv();
        List<product> sample = storage.load(Path.of("data/sample/products.csv"));
        bench service = new bench();
        List<Integer> sizes = List.of(100, 1_000, 10_000, 100_000);
        String[] ops = {"hash_lookup", "avl_range", "heap_peek", "heap_topk"};

        System.out.println("=== StockFlow DSA Benchmark (Java 17, JVM warmup enabled) ===");
        System.out.printf("%-12s %8s %12s %12s %10s %10s %10s%n",
                "Operation", "Size", "DSA (ms)", "Base (ms)", "Speedup", "Build(ms)", "Upd(ms)");
        System.out.println("-".repeat(82));

        for (String op : ops) {
            int iters = op.equals("heap_topk") ? 10 : 30;
            List<Map<String, Object>> results = service.run(op, sample, sizes, iters, true);
            for (Map<String, Object> r : results) {
                System.out.printf("%-12s %8d %12.6f %12.6f %9.1fx %10.3f %10.6f%n",
                        r.get("operation"),
                        ((Number) r.get("datasetSize")).intValue(),
                        ((Number) r.get("dsaMeanMs")).doubleValue(),
                        ((Number) r.get("baselineMeanMs")).doubleValue(),
                        ((Number) r.get("speedup")).doubleValue(),
                        ((Number) r.get("buildTimeMs")).doubleValue(),
                        ((Number) r.get("updateTimeMs")).doubleValue());
            }
        }
    }

    static Map<String, Object> buildPoint(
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

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private static double round4(double v) { return Math.round(v * 10_000.0) / 10_000.0; }
    private static double round6(double v) { return Math.round(v * 1_000_000.0) / 1_000_000.0; }
}
