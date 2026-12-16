package stockflow.benchmark;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.hash;
import stockflow.shared.product;

// M2 phụ trách phép đo tìm kiếm (bộ đo tìm kiếm nằm cạnh các benchmark khác).
// M1 giải thích thuật toán Hash được đo.
public class hash_bench {
    public static Map<String, Object> runFullSuite(List<Integer> sizes, int iterations, boolean warmup) {
        List<Integer> targetSizes = (sizes == null || sizes.isEmpty())
                ? List.of(100, 1_000, 10_000, 100_000)
                : sizes;
        int safeIters = Math.max(5, Math.min(iterations, 500));
        List<Map<String, Object>> scaling = new ArrayList<>();
        for (int n : targetSizes) {
            scaling.add(search_cases.benchmarkScale(n, safeIters, warmup));
        }

        List<Map<String, Object>> loadFactorStudy = search_cases.benchmarkLoadFactorImpact(10_000, safeIters, warmup);
        List<Map<String, Object>> keyDistributionStudy = search_cases.benchmarkKeyDistributionImpact(1_024, safeIters, warmup);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("member", "M2 - Huỳnh Thanh Huy (25110210)");
        report.put("iterations", safeIters);
        report.put("warmup", warmup);
        report.put("scalingComparison", scaling);
        report.put("loadFactorImpact", loadFactorStudy);
        report.put("keyDistributionImpact", keyDistributionStudy);
        return report;
    }

    public static product linearSearchBySku(List<product> list, String sku) {
        String key = hash.normalizeKey(sku);
        for (product p : list) {
            if (p.getSku().equalsIgnoreCase(key)) {
                return p;
            }
        }
        return null;
    }

    public static product binarySearchBySku(List<product> sortedList, String sku) {
        String key = hash.normalizeKey(sku);
        int low = 0;
        int high = sortedList.size() - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            product midProd = sortedList.get(mid);
            int cmp = hash.normalizeKey(midProd.getSku()).compareTo(key);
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
    interface IterationWork {
        long run(int iteration);
    }

    static double measureAvgMs(int iterations, IterationWork work) {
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

    static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    static double round4(double v) { return Math.round(v * 10_000.0) / 10_000.0; }
    static double round6(double v) { return Math.round(v * 1_000_000.0) / 1_000_000.0; }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        Map<String, Object> report = runFullSuite(List.of(100, 1_000, 10_000, 100_000), 40, true);
        System.out.println("=== M2 - DO TIM KIEM: Linear vs Binary vs Custom HashTable ===");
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
