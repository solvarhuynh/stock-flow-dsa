package stockflow.benchmark;

import java.util.List;
import java.util.Map;
import stockflow.members.m4.alerts;
import stockflow.members.m4.heap;
import stockflow.shared.product;

// Đo peek và Top K trên Min Heap thật.
public class heap_bench {
    static Map<String, Object> measureHeapPeek(List<product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        long buildStart = System.nanoTime();
        heap heap = new heap(n);
        for (product p : dataset) {
            heap.insert(p);
        }
        double buildMs = (System.nanoTime() - buildStart) / 1_000_000.0;
        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 5; w++) {
                product p1 = heap.peek();
                product p2 = baseline.linearFindMinStock(dataset);
                if (p1 != null) checksum += p1.getStock();
                if (p2 != null) checksum += p2.getStock();
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];
        for (int it = 0; it < iterations; it++) {
            long s1 = System.nanoTime();
            product p1 = heap.peek();
            long e1 = System.nanoTime();
            if (p1 != null) checksum += p1.getStock();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;
            long s2 = System.nanoTime();
            product p2 = baseline.linearFindMinStock(dataset);
            long e2 = System.nanoTime();
            if (p2 != null) checksum += p2.getStock();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        product target = dataset.get(n / 2);
        target.setStock(target.getStock() + 1);
        long uStart = System.nanoTime();
        heap.update(target);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return bench.buildPoint(
                "heap_peek", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(1)", "O(n)", checksum);
    }

    static Map<String, Object> measureHeapTopK(List<product> dataset, int iterations, boolean warmup) {
        int n = dataset.size();
        int k = Math.min(10, n);
        long buildStart = System.nanoTime();
        heap heap = new heap(n);
        for (product p : dataset) {
            heap.insert(p);
        }
        double buildMs = (System.nanoTime() - buildStart) / 1_000_000.0;
        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 3; w++) {
                checksum += new alerts(heap).getTopLowestStock(k).size();
                checksum += baseline.sortAndTakeTopK(dataset, k).size();
            }
        }

        double[] dsaSamples = new double[iterations];
        double[] baseSamples = new double[iterations];
        for (int it = 0; it < iterations; it++) {
            long s1 = System.nanoTime();
            List<product> r1 = new alerts(heap).getTopLowestStock(k);
            long e1 = System.nanoTime();
            checksum += r1.size();
            dsaSamples[it] = (e1 - s1) / 1_000_000.0;
            long s2 = System.nanoTime();
            List<product> r2 = baseline.sortAndTakeTopK(dataset, k);
            long e2 = System.nanoTime();
            checksum += r2.size();
            baseSamples[it] = (e2 - s2) / 1_000_000.0;
        }

        product target = dataset.get(n / 2);
        target.setStock(Math.max(0, target.getStock() - 1));
        long uStart = System.nanoTime();
        heap.update(target);
        double updateMs = (System.nanoTime() - uStart) / 1_000_000.0;

        return bench.buildPoint(
                "heap_topk", n, iterations, dsaSamples, baseSamples, buildMs, updateMs,
                "O(k log k)", "O(n log n)", checksum);
    }
}
