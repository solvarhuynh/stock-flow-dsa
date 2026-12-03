package stockflow.benchmark;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.ProductCsvStorage;
import stockflow.shared.Product;
import stockflow.shared.DataGenerator;

/**
 * CLI runner for executing StockFlow benchmarks across 100, 1,000, 10,000, and 100,000 products.
 */
public class BenchmarkCli {
    public static void main(String[] args) throws Exception {
        DataGenerator.ensureDefaultSamples();
        ProductCsvStorage storage = new ProductCsvStorage();
        List<Product> sample = storage.load(Path.of("backend/data/sample/products.csv"));
        BenchmarkService service = new BenchmarkService();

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
}
