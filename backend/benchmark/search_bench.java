package stockflow.benchmark;

import java.util.List;
import java.util.Map;
import stockflow.members.m1.hash;
import stockflow.members.m2.avl;
import stockflow.shared.product;

// Đo tra SKU và khoảng giá; tách thời gian dựng cấu trúc và truy vấn.
public class search_bench {
    static Map<String, Object> measureHashLookup(List<product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        // Measure build time
        long buildStart = System.nanoTime();
        hash table = new hash();
        for (product p : dataset) {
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
                    product p = table.get(sku);
                    if (p != null) checksum += p.getPrice();
                    product b = baseline.linearSearchBySku(dataset, sku);
                    if (b != null) checksum += b.getPrice();
                }
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];
        for (int it = 0; it < iterations; it++) {
            String target = probeSkus[it % probeCount];
            long s1 = System.nanoTime();
            product found = table.get(target);
            long e1 = System.nanoTime();
            if (found != null) checksum += found.getStock();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;
            long s2 = System.nanoTime();
            product baseFound = baseline.linearSearchBySku(dataset, target);
            long e2 = System.nanoTime();
            if (baseFound != null) checksum += baseFound.getStock();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        // Measure update (put existing key)
        product sample = dataset.get(n / 2);
        long uStart = System.nanoTime();
        table.put(sample);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return bench.buildPoint(
                "hash_lookup", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(1) trung bình", "O(n)", checksum);
    }

    static Map<String, Object> measureAvlRange(List<product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        long buildStart = System.nanoTime();
        avl avl = new avl();
        for (product p : dataset) {
            avl.insert(p);
        }
        double buildMs = (System.nanoTime() - buildStart) / 1_000_000.0;

        // Price band matching ~25% of the products (k grows with n)
        long minPrice = 500_000L;
        long maxPrice = 950_000L;
        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 3; w++) {
                checksum += avl.rangeSearch(minPrice, maxPrice).products.size();
                checksum += baseline.linearRangeAndMergeSort(dataset, minPrice, maxPrice).size();
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];
        for (int it = 0; it < iterations; it++) {
            long s1 = System.nanoTime();
            List<product> r1 = avl.rangeSearch(minPrice, maxPrice).products;
            long e1 = System.nanoTime();
            checksum += r1.size();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;
            long s2 = System.nanoTime();
            List<product> r2 = baseline.linearRangeAndMergeSort(dataset, minPrice, maxPrice);
            long e2 = System.nanoTime();
            checksum += r2.size();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        // Measure price update in AVL
        product target = dataset.get(n / 2);
        long oldPrice = target.getPrice();
        long uStart = System.nanoTime();
        avl.updatePrice(target, oldPrice, oldPrice + 5_000L);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return bench.buildPoint(
                "avl_range", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(log n + k)", "O(n + k log k)", checksum);
    }
}
