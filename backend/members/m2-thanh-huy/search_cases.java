package stockflow.members.m2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.hash;
import stockflow.shared.data;
import stockflow.shared.product;

import static stockflow.members.m2.hash_bench.*;

// Thí nghiệm hệ số tải và các họ khóa va chạm djb2.
public class search_cases {
    public static List<Map<String, Object>> benchmarkLoadFactorImpact(int n, int iterations, boolean warmup) {
        double[] thresholds = {0.50, 0.75, 1.50, 3.00};
        List<product> dataset = data.generateSyntheticProducts(n, 20260909L);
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
            hash table = new hash(16, threshold);
            for (product p : dataset) {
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
                product p = table.get(hitSkus[it % probeCount]);
                return p == null ? 0L : p.getPrice();
            });
            double missMs = measureAvgMs(iterations * 4, it -> {
                product p = table.get(missSkus[it % probeCount]);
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

    public static List<Map<String, Object>> benchmarkKeyDistributionImpact(int n, int iterations, boolean warmup) {
        String ts = "2026-03-01T00:00:00";
        List<product> uniform = data.generateSyntheticProducts(n, 20260909L);
        List<product> commonPrefix = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String sku = String.format("VN-HCMUTE-WAREHOUSE-2026-ELEC-%06d", i);
            commonPrefix.add(new product(sku, "Prefix Item " + i, "Electronics", 200_000L, 10, 5, ts, ts));
        }

        // Exact djb2 collision family: 2^10 = 1,024 distinct SKUs with identical hash value
        int bits = 10;
        int collidingCount = Math.min(n, 1 << bits);
        List<product> adversarial = new ArrayList<>(collidingCount);
        for (int mask = 0; mask < collidingCount; mask++) {
            StringBuilder sb = new StringBuilder("COL-");
            for (int b = 0; b < bits; b++) {
                sb.append(((mask >> b) & 1) == 0 ? "0Q" : "10");
            }
            adversarial.add(new product(sb.toString(), "Colliding " + mask, "Test", 100_000L, 10, 5, ts, ts));
        }

        List<Map<String, Object>> out = new ArrayList<>();
        out.add(measureDistributionCase("Uniform SKU (SF-000001..)", uniform, iterations, warmup));
        out.add(measureDistributionCase("Common Prefix (VN-HCMUTE-...)", commonPrefix, iterations, warmup));
        out.add(measureDistributionCase("Adversarial djb2 Collision (worst-case O(n))", adversarial, iterations, warmup));
        return out;
    }

    private static Map<String, Object> measureDistributionCase(
            String label, List<product> products, int iterations, boolean warmup) {
        hash table = new hash();
        for (product p : products) {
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
            product p = table.get(probes[it % probeCount]);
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

    public static Map<String, Object> benchmarkScale(int n, int iterations, boolean warmup) {
        List<product> dataset = data.generateSyntheticProducts(n, 20260909L);

        // 1. Measure Hash Table build time
        long buildStart = System.nanoTime();
        hash hashTable = new hash();
        for (product p : dataset) {
            hashTable.put(p);
        }
        double hashBuildMs = (System.nanoTime() - buildStart) / 1_000_000.0;

        // 2. Measure Sorting time for Binary Search baseline
        List<product> sorted = new ArrayList<>(dataset);
        long sortStart = System.nanoTime();
        sorted.sort(Comparator.comparing(p -> hash.normalizeKey(p.getSku())));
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
                    product p1 = hashTable.get(hitSkus[i]);
                    product p2 = binarySearchBySku(sorted, hitSkus[i]);
                    product p3 = linearSearchBySku(dataset, hitSkus[i]);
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
            product p = linearSearchBySku(dataset, hitSkus[it % probeCount]);
            return p == null ? 0L : p.getPrice();
        });
        double binaryHitMs = measureAvgMs(iterations, it -> {
            product p = binarySearchBySku(sorted, hitSkus[it % probeCount]);
            return p == null ? 0L : p.getPrice();
        });
        double hashHitMs = measureAvgMs(iterations, it -> {
            product p = hashTable.get(hitSkus[it % probeCount]);
            return p == null ? 0L : p.getPrice();
        });

        // Measure MISS searches
        double linearMissMs = measureAvgMs(iterations, it -> {
            product p = linearSearchBySku(dataset, missSkus[it % probeCount]);
            return p == null ? 1L : 0L;
        });
        double binaryMissMs = measureAvgMs(iterations, it -> {
            product p = binarySearchBySku(sorted, missSkus[it % probeCount]);
            return p == null ? 1L : 0L;
        });
        double hashMissMs = measureAvgMs(iterations, it -> {
            product p = hashTable.get(missSkus[it % probeCount]);
            return p == null ? 1L : 0L;
        });

        // Measure Insert + Delete on hash
        String ts = "2026-03-01T00:00:00";
        long insertNsTotal = 0;
        long deleteNsTotal = 0;
        for (int it = 0; it < iterations; it++) {
            String tempSku = "SF-TEMP-" + it;
            product temp = new product(tempSku, "Temp", "Test", 100_000L, 10, 5, ts, ts);
            long insStart = System.nanoTime();
            hashTable.put(temp);
            insertNsTotal += (System.nanoTime() - insStart);
            long delStart = System.nanoTime();
            product removed = hashTable.remove(tempSku);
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
}
