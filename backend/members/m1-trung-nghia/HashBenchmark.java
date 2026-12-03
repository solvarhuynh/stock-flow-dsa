package stockflow.members.m1;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.DataGenerator;
import stockflow.shared.Product;

/**
 * In-depth Hash Table benchmark suite for M1 (Huynh Trung Nghia - 24133903).
 *
 * Compares Linear Search O(n), Binary Search on sorted list O(log n),
 * and custom ProductHashTable O(1) average across 100 / 1,000 / 10,000 / 100,000 products:
 * - Hit search (existing SKU) & Miss search (non-existing SKU)
 * - Build / Sort cost separated from query latency
 * - Insert & Delete latency on ProductHashTable
 * - Impact of Load Factor thresholds (0.50, 0.75, 1.50, 3.00)
 * - Impact of Key Distribution (uniform SKUs vs common-prefix vs djb2-colliding keys)
 */
public class HashBenchmark {

    public static Map<String, Object> runFullSuite(List<Integer> sizes, int iterations, boolean warmup) {
        List<Integer> targetSizes = (sizes == null || sizes.isEmpty())
                ? List.of(100, 1_000, 10_000, 100_000)
                : sizes;
        int safeIters = Math.max(5, Math.min(iterations, 500));

        List<Map<String, Object>> scaling = new ArrayList<>();
        for (int n : targetSizes) {
            scaling.add(benchmarkScale(n, safeIters, warmup));
        }

        List<Map<String, Object>> loadFactorStudy = benchmarkLoadFactorImpact(10_000, safeIters, warmup);
        List<Map<String, Object>> keyDistributionStudy = benchmarkKeyDistributionImpact(1_024, safeIters, warmup);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("member", "M1 - Huỳnh Trung Nghĩa (24133903)");
        report.put("iterations", safeIters);
        report.put("warmup", warmup);
        report.put("scalingComparison", scaling);
        report.put("loadFactorImpact", loadFactorStudy);
        report.put("keyDistributionImpact", keyDistributionStudy);
        return report;
    }

    public static Map<String, Object> benchmarkScale(int n, int iterations, boolean warmup) {
        List<Product> dataset = DataGenerator.generateSyntheticProducts(n, 20260909L);

        // 1. Measure Hash Table build time
        long buildStart = System.nanoTime();
        ProductHashTable hashTable = new ProductHashTable();
        for (Product p : dataset) {
            hashTable.put(p);
        }
        double hashBuildMs = (System.nanoTime() - buildStart) / 1_000_000.0;

        // 2. Measure Sorting time for Binary Search baseline
        List<Product> sorted = new ArrayList<>(dataset);
        long sortStart = System.nanoTime();
        sorted.sort(Comparator.comparing(p -> ProductHashTable.normalizeKey(p.getSku())));
        double binarySortMs = (System.nanoTime() - sortStart) / 1_000_000.0;

        // Probe keys: distributed hits + misses
        int probeCount = Math.min(25, n);
        String[] hitSkus = new String[probeCount];
        String[] missSkus = new String[probeCount];
        for (int i = 0; i < probeCount; i++) {
            int idx = (int) ((long) i * (n - 1) / Math.max(1, probeCount - 1));
            hitSkus[i] = dataset.get(idx).getSku();
            missSkus[i] = String.format("SF-MISS-%06d", i + 1);
        }

        long checksum = 0;
        if (warmup) {
            for (int w = 0; w < 5; w++) {
                for (int i = 0; i < probeCount; i++) {
                    Product p1 = hashTable.get(hitSkus[i]);
                    Product p2 = binarySearchBySku(sorted, hitSkus[i]);
                    Product p3 = linearSearchBySku(dataset, hitSkus[i]);
                    if (p1 != null) checksum += p1.getPrice();
                    if (p2 != null) checksum += p2.getPrice();
                    if (p3 != null) checksum += p3.getPrice();
                    if (hashTable.get(missSkus[i]) == null) checksum++;
                    if (binarySearchBySku(sorted, missSkus[i]) == null) checksum++;
                    if (linearSearchBySku(dataset, missSkus[i]) == null) checksum++;
                }
            }
        }

        // Measure HIT searches
        double linearHitMs = measureAvgMs(iterations, it -> {
            Product p = linearSearchBySku(dataset, hitSkus[it % probeCount]);
            return p == null ? 0L : p.getPrice();
        });
        double binaryHitMs = measureAvgMs(iterations, it -> {
            Product p = binarySearchBySku(sorted, hitSkus[it % probeCount]);
            return p == null ? 0L : p.getPrice();
        });
        double hashHitMs = measureAvgMs(iterations, it -> {
            Product p = hashTable.get(hitSkus[it % probeCount]);
            return p == null ? 0L : p.getPrice();
        });

        // Measure MISS searches
        double linearMissMs = measureAvgMs(iterations, it -> {
            Product p = linearSearchBySku(dataset, missSkus[it % probeCount]);
            return p == null ? 1L : 0L;
        });
        double binaryMissMs = measureAvgMs(iterations, it -> {
            Product p = binarySearchBySku(sorted, missSkus[it % probeCount]);
            return p == null ? 1L : 0L;
        });
        double hashMissMs = measureAvgMs(iterations, it -> {
            Product p = hashTable.get(missSkus[it % probeCount]);
            return p == null ? 1L : 0L;
        });

        // Measure Insert + Delete on ProductHashTable
        String ts = "2026-03-01T00:00:00";
        long insertNsTotal = 0;
        long deleteNsTotal = 0;
        for (int it = 0; it < iterations; it++) {
            String tempSku = "SF-TEMP-" + it;
            Product temp = new Product(tempSku, "Temp", "Test", 100_000L, 10, 5, ts, ts);
            long insStart = System.nanoTime();
            hashTable.put(temp);
            insertNsTotal += (System.nanoTime() - insStart);

            long delStart = System.nanoTime();
            Product removed = hashTable.remove(tempSku);
            deleteNsTotal += (System.nanoTime() - delStart);
            if (removed != null) checksum += removed.getStock();
        }
        double hashInsertMs = (insertNsTotal / (double) iterations) / 1_000_000.0;
        double hashDeleteMs = (deleteNsTotal / (double) iterations) / 1_000_000.0;

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("datasetSize", n);
        row.put("hashBuildMs", round4(hashBuildMs));
        row.put("binarySortMs", round4(binarySortMs));
        row.put("linearHitMs", round6(linearHitMs));
        row.put("binaryHitMs", round6(binaryHitMs));
        row.put("hashHitMs", round6(hashHitMs));
        row.put("linearMissMs", round6(linearMissMs));
        row.put("binaryMissMs", round6(binaryMissMs));
        row.put("hashMissMs", round6(hashMissMs));
        row.put("hashInsertMs", round6(hashInsertMs));
        row.put("hashDeleteMs", round6(hashDeleteMs));
        row.put("speedupVsLinearHit", hashHitMs > 0 ? round2(linearHitMs / hashHitMs) : 0.0);
        row.put("speedupVsBinaryHit", hashHitMs > 0 ? round2(binaryHitMs / hashHitMs) : 0.0);
        row.put("capacity", hashTable.capacity());
        row.put("loadFactor", round4(hashTable.loadFactor()));
        row.put("collisionBuckets", hashTable.getCollisionBucketsCount());
        row.put("collisionEntries", hashTable.getCollisionEntriesCount());
        row.put("maxChainLength", hashTable.getMaxChainLength());
        row.put("rehashCount", hashTable.getRehashCount());
        row.put("checksum", checksum);
        return row;
    }

    public static List<Map<String, Object>> benchmarkLoadFactorImpact(int n, int iterations, boolean warmup) {
        double[] thresholds = {0.50, 0.75, 1.50, 3.00};
        List<Product> dataset = DataGenerator.generateSyntheticProducts(n, 20260909L);
        int probeCount = Math.min(30, n);
        String[] hitSkus = new String[probeCount];
        String[] missSkus = new String[probeCount];
        for (int i = 0; i < probeCount; i++) {
            hitSkus[i] = dataset.get((i * (n - 1)) / Math.max(1, probeCount - 1)).getSku();
            missSkus[i] = "LF-MISS-" + i;
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (double threshold : thresholds) {
            long bStart = System.nanoTime();
            ProductHashTable table = new ProductHashTable(16, threshold);
            for (Product p : dataset) {
                table.put(p);
            }
            double buildMs = (System.nanoTime() - bStart) / 1_000_000.0;

            if (warmup) {
                for (int w = 0; w < 5; w++) {
                    for (String s : hitSkus) table.get(s);
                    for (String s : missSkus) table.get(s);
                }
            }

            double hitMs = measureAvgMs(iterations * 4, it -> {
                Product p = table.get(hitSkus[it % probeCount]);
                return p == null ? 0L : p.getPrice();
            });
            double missMs = measureAvgMs(iterations * 4, it -> {
                Product p = table.get(missSkus[it % probeCount]);
                return p == null ? 1L : 0L;
            });

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("threshold", threshold);
            item.put("datasetSize", n);
            item.put("capacity", table.capacity());
            item.put("actualLoadFactor", round4(table.loadFactor()));
            item.put("rehashCount", table.getRehashCount());
            item.put("collisionBuckets", table.getCollisionBucketsCount());
            item.put("collisionEntries", table.getCollisionEntriesCount());
            item.put("maxChainLength", table.getMaxChainLength());
            item.put("avgChainLength", table.getAverageNonEmptyChainLength());
            item.put("buildMs", round4(buildMs));
            item.put("hitSearchMs", round6(hitMs));
            item.put("missSearchMs", round6(missMs));
            rows.add(item);
        }
        return rows;
    }

    /**
     * Compares uniform SKUs, long-common-prefix SKUs, and mathematically colliding djb2 keys.
     * Note: In djb2 (h*33 + c), uppercase "0Q" (48*33 + 81 = 1665) and "10" (49*33 + 48 = 1665)
     * produce identical hashes, so 10-bit combinations create 1,024 distinct SKUs hashing to 1 bucket!
     */
    public static List<Map<String, Object>> benchmarkKeyDistributionImpact(int n, int iterations, boolean warmup) {
        String ts = "2026-03-01T00:00:00";
        List<Product> uniform = DataGenerator.generateSyntheticProducts(n, 20260909L);

        List<Product> commonPrefix = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String sku = String.format("VN-HCMUTE-WAREHOUSE-2026-ELEC-%06d", i);
            commonPrefix.add(new Product(sku, "Prefix Item " + i, "Electronics", 200_000L, 10, 5, ts, ts));
        }

        // Exact djb2 collision family: 2^10 = 1,024 distinct SKUs with identical hash value
        int bits = 10;
        int collidingCount = Math.min(n, 1 << bits);
        List<Product> adversarial = new ArrayList<>(collidingCount);
        for (int mask = 0; mask < collidingCount; mask++) {
            StringBuilder sb = new StringBuilder("COL-");
            for (int b = 0; b < bits; b++) {
                sb.append(((mask >> b) & 1) == 0 ? "0Q" : "10");
            }
            adversarial.add(new Product(sb.toString(), "Colliding " + mask, "Test", 100_000L, 10, 5, ts, ts));
        }

        List<Map<String, Object>> out = new ArrayList<>();
        out.add(measureDistributionCase("Uniform SKU (SF-000001..)", uniform, iterations, warmup));
        out.add(measureDistributionCase("Common Prefix (VN-HCMUTE-...)", commonPrefix, iterations, warmup));
        out.add(measureDistributionCase("Adversarial djb2 Collision (worst-case O(n))", adversarial, iterations, warmup));
        return out;
    }

    private static Map<String, Object> measureDistributionCase(
            String label, List<Product> products, int iterations, boolean warmup) {
        ProductHashTable table = new ProductHashTable();
        for (Product p : products) {
            table.put(p);
        }
        int probeCount = Math.min(20, products.size());
        String[] probes = new String[probeCount];
        for (int i = 0; i < probeCount; i++) {
            probes[i] = products.get((i * (products.size() - 1)) / Math.max(1, probeCount - 1)).getSku();
        }
        if (warmup) {
            for (int w = 0; w < 5; w++) {
                for (String s : probes) table.get(s);
            }
        }
        double avgHitMs = measureAvgMs(iterations * 3, it -> {
            Product p = table.get(probes[it % probeCount]);
            return p == null ? 0L : p.getPrice();
        });

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("distribution", label);
        row.put("datasetSize", products.size());
        row.put("capacity", table.capacity());
        row.put("usedBuckets", table.getUsedBucketsCount());
        row.put("collisionBuckets", table.getCollisionBucketsCount());
        row.put("collisionEntries", table.getCollisionEntriesCount());
        row.put("maxChainLength", table.getMaxChainLength());
        row.put("avgChainLength", table.getAverageNonEmptyChainLength());
        row.put("avgHitSearchMs", round6(avgHitMs));
        return row;
    }

    public static Product linearSearchBySku(List<Product> list, String sku) {
        String key = ProductHashTable.normalizeKey(sku);
        for (Product p : list) {
            if (p.getSku().equalsIgnoreCase(key)) {
                return p;
            }
        }
        return null;
    }

    public static Product binarySearchBySku(List<Product> sortedList, String sku) {
        String key = ProductHashTable.normalizeKey(sku);
        int low = 0;
        int high = sortedList.size() - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            Product midProd = sortedList.get(mid);
            int cmp = ProductHashTable.normalizeKey(midProd.getSku()).compareTo(key);
            if (cmp == 0) {
                return midProd;
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return null;
    }

    @FunctionalInterface
    private interface IterationWork {
        long run(int iteration);
    }

    private static double measureAvgMs(int iterations, IterationWork work) {
        long sink = 0;
        long totalNs = 0;
        for (int i = 0; i < iterations; i++) {
            long start = System.nanoTime();
            sink += work.run(i);
            totalNs += (System.nanoTime() - start);
        }
        if (sink == Long.MIN_VALUE) {
            System.out.print("");
        }
        return (totalNs / (double) iterations) / 1_000_000.0;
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

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        Map<String, Object> report = runFullSuite(List.of(100, 1_000, 10_000, 100_000), 40, true);

        System.out.println("=== M1 HASH TABLE BENCHMARK: Linear vs Binary vs Custom HashTable ===");
        System.out.printf("%-8s %10s %10s %10s %10s %10s %10s %8s %8s %7s%n",
                "N", "LinHit", "BinHit", "HashHit", "LinMiss", "BinMiss", "HashMiss", "Build", "Sort", "MaxCh");
        System.out.println("-".repeat(102));
        for (Map<String, Object> r : (List<Map<String, Object>>) report.get("scalingComparison")) {
            System.out.printf("%-8d %10.6f %10.6f %10.6f %10.6f %10.6f %10.6f %8.2f %8.2f %7d%n",
                    ((Number) r.get("datasetSize")).intValue(),
                    ((Number) r.get("linearHitMs")).doubleValue(),
                    ((Number) r.get("binaryHitMs")).doubleValue(),
                    ((Number) r.get("hashHitMs")).doubleValue(),
                    ((Number) r.get("linearMissMs")).doubleValue(),
                    ((Number) r.get("binaryMissMs")).doubleValue(),
                    ((Number) r.get("hashMissMs")).doubleValue(),
                    ((Number) r.get("hashBuildMs")).doubleValue(),
                    ((Number) r.get("binarySortMs")).doubleValue(),
                    ((Number) r.get("maxChainLength")).intValue());
        }

        System.out.println("\n=== LOAD FACTOR IMPACT (N = 10,000) ===");
        System.out.printf("%-10s %10s %10s %10s %10s %8s %10s %10s%n",
                "Threshold", "Capacity", "ActualLF", "Rehashes", "Collis.", "MaxCh", "Hit(ms)", "Miss(ms)");
        System.out.println("-".repeat(86));
        for (Map<String, Object> r : (List<Map<String, Object>>) report.get("loadFactorImpact")) {
            System.out.printf("%-10.2f %10d %10.4f %10d %10d %8d %10.6f %10.6f%n",
                    ((Number) r.get("threshold")).doubleValue(),
                    ((Number) r.get("capacity")).intValue(),
                    ((Number) r.get("actualLoadFactor")).doubleValue(),
                    ((Number) r.get("rehashCount")).intValue(),
                    ((Number) r.get("collisionEntries")).intValue(),
                    ((Number) r.get("maxChainLength")).intValue(),
                    ((Number) r.get("hitSearchMs")).doubleValue(),
                    ((Number) r.get("missSearchMs")).doubleValue());
        }

        System.out.println("\n=== KEY DISTRIBUTION IMPACT (N = 1,024) ===");
        System.out.printf("%-44s %8s %10s %8s %10s%n",
                "Distribution", "UsedBkt", "Collis.", "MaxCh", "Hit(ms)");
        System.out.println("-".repeat(86));
        for (Map<String, Object> r : (List<Map<String, Object>>) report.get("keyDistributionImpact")) {
            System.out.printf("%-44s %8d %10d %8d %10.6f%n",
                    r.get("distribution"),
                    ((Number) r.get("usedBuckets")).intValue(),
                    ((Number) r.get("collisionEntries")).intValue(),
                    ((Number) r.get("maxChainLength")).intValue(),
                    ((Number) r.get("avgHitSearchMs")).doubleValue());
        }
    }
}
