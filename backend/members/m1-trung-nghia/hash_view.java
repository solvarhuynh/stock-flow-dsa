package stockflow.members.m1;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.hash.Entry;
import stockflow.shared.product;

// Lớp chỉ đọc: trace tra cứu, thống kê va chạm và snapshot cho DSA Lab.
// Không lưu dữ liệu riêng; mọi số liệu đọc trực tiếp từ bảng băm thật của hash.
public class hash_view {
    private final hash table;

    hash_view(hash table) { this.table = table; }

    // Tra SKU nhưng ghi lại bucket, số so sánh và thời gian để giải thích O(1) trung bình.
    public LookupResult getWithTrace(String sku) {
        String key = hash.normalizeKey(sku);
        long startNs = System.nanoTime();
        long hashValue = hash.computeHash(key);
        int idx = table.bucketIndexFor(hashValue, table.buckets.length);
        product found = null;
        int comparisons = 0;
        int chainLength = 0;
        for (Entry current = table.buckets[idx]; current != null; current = current.next) {
            chainLength++;
            if (found == null) {
                comparisons++;
                if (current.key.equals(key)) {
                    found = current.value;
                }
            }
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        LookupTrace trace = new LookupTrace(
                key, Long.toString(hashValue), idx, chainLength, comparisons, round4(elapsedMs), found != null);
        return new LookupResult(found, trace);
    }

    public int getCollisionBucketsCount() {
        int count = 0;
        for (Entry head : table.buckets) {
            if (head != null && head.next != null) {
                count++;
            }
        }
        return count;
    }

    public int getCollisionEntriesCount() {
        int collisions = 0;
        for (Entry head : table.buckets) {
            int len = chainLength(head);
            if (len > 1) {
                collisions += len - 1;
            }
        }
        return collisions;
    }

    public int getMaxChainLength() {
        int max = 0;
        for (Entry head : table.buckets) {
            max = Math.max(max, chainLength(head));
        }
        return max;
    }

    public int getUsedBucketsCount() {
        int used = 0;
        for (Entry head : table.buckets) {
            if (head != null) {
                used++;
            }
        }
        return used;
    }

    public double getAverageNonEmptyChainLength() {
        int used = getUsedBucketsCount();
        return used == 0 ? 0.0 : round4((double) table.size / used);
    }

    // Phân bố độ dài chuỗi: "0" là số bucket rỗng, "1" là bucket có đúng 1 phần tử...
    // Đếm bằng mảng nên không cần TreeMap (cấu trúc bị cấm thay thế).
    public Map<String, Integer> getChainLengthDistribution() {
        int[] counts = new int[getMaxChainLength() + 1];
        for (Entry head : table.buckets) {
            counts[chainLength(head)]++;
        }
        Map<String, Integer> out = new LinkedHashMap<>();
        for (int len = 0; len < counts.length; len++) {
            if (counts[len] > 0) {
                out.put(String.valueOf(len), counts[len]);
            }
        }
        return out;
    }

    private static int chainLength(Entry head) {
        int len = 0;
        for (Entry current = head; current != null; current = current.next) {
            len++;
        }
        return len;
    }

    // Snapshot giới hạn số bucket hiển thị, ưu tiên bucket va chạm và bucket của SKU đang xem.
    public Map<String, Object> getSnapshot(int limit, String focusSku) {
        int safeLimit = Math.max(1, Math.min(limit, 64));
        List<Integer> selected = new ArrayList<>();
        int focusBucket = -1;
        if (focusSku != null && !focusSku.trim().isEmpty()) {
            focusBucket = table.bucketIndexFor(hash.computeHash(hash.normalizeKey(focusSku)), table.buckets.length);
            selected.add(focusBucket);
        }
        if (table.buckets.length <= safeLimit) {
            for (int i = 0; i < table.buckets.length; i++) {
                if (!selected.contains(i)) {
                    selected.add(i);
                }
            }
        } else {
            for (int i = 0; i < table.buckets.length && selected.size() < safeLimit; i++) {
                Entry head = table.buckets[i];
                if (i != focusBucket && head != null && head.next != null) {
                    selected.add(i);
                }
            }
            for (int i = 0; i < table.buckets.length && selected.size() < safeLimit; i++) {
                if (i != focusBucket && !selected.contains(i) && table.buckets[i] != null) {
                    selected.add(i);
                }
            }
        }
        selected.sort(Integer::compareTo);

        List<Map<String, Object>> buckets = new ArrayList<>(selected.size());
        for (int idx : selected) {
            List<Map<String, Object>> entries = new ArrayList<>();
            for (Entry current = table.buckets[idx]; current != null; current = current.next) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("sku", current.value.getSku());
                item.put("name", current.value.getName());
                item.put("price", current.value.getPrice());
                item.put("stock", current.value.getStock());
                item.put("hashValue", Long.toString(hash.computeHash(current.key)));
                entries.add(item);
            }
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("index", idx);
            view.put("chainLength", entries.size());
            view.put("collision", entries.size() > 1);
            view.put("entries", entries);
            buckets.add(view);
        }

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("size", table.size);
        snapshot.put("capacity", table.buckets.length);
        snapshot.put("loadFactor", round4(table.loadFactor()));
        snapshot.put("loadFactorThreshold", table.loadFactorThreshold);
        snapshot.put("usedBuckets", getUsedBucketsCount());
        snapshot.put("emptyBuckets", table.buckets.length - getUsedBucketsCount());
        snapshot.put("collisionBuckets", getCollisionBucketsCount());
        snapshot.put("collisionEntries", getCollisionEntriesCount());
        snapshot.put("maxChainLength", getMaxChainLength());
        snapshot.put("avgNonEmptyChainLength", getAverageNonEmptyChainLength());
        snapshot.put("chainDistribution", getChainLengthDistribution());
        snapshot.put("rehashCount", table.rehashCount);
        snapshot.put("lastRehash", table.lastRehash == null ? null : table.lastRehash.toMap());
        snapshot.put("focusBucket", focusBucket);
        snapshot.put("buckets", buckets);
        return snapshot;
    }

    static double round4(double value) {
        return Math.round(value * 10_000.0) / 10_000.0;
    }

    // Kết quả tra cứu kèm số đo dùng để giải thích thuật toán.
    public static final class LookupTrace {
        public final String input;
        public final String hashValue;
        public final int bucketIndex;
        public final int bucketSize;
        public final int comparisons;
        public final double elapsedMs;
        public final String complexity;
        public final boolean found;

        public LookupTrace(String input, String hashValue, int bucketIndex, int bucketSize,
                           int comparisons, double elapsedMs, boolean found) {
            this.input = input;
            this.hashValue = hashValue;
            this.bucketIndex = bucketIndex;
            this.bucketSize = bucketSize;
            this.comparisons = comparisons;
            this.elapsedMs = elapsedMs;
            this.found = found;
            this.complexity = "O(1) trung bình (O(n) xấu nhất)";
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("input", input);
            map.put("hashValue", hashValue);
            map.put("bucketIndex", bucketIndex);
            map.put("bucketSize", bucketSize);
            map.put("comparisons", comparisons);
            map.put("elapsedMs", elapsedMs);
            map.put("complexity", complexity);
            map.put("found", found);
            return map;
        }
    }

    public static final class LookupResult {
        public final product product;
        public final LookupTrace trace;

        public LookupResult(product product, LookupTrace trace) {
            this.product = product;
            this.trace = trace;
        }
    }

    // Ghi lại mỗi lần băm lại để giải thích hệ số tải trước/sau.
    public static final class RehashRecord {
        public final int rehashIndex;
        public final int oldCapacity;
        public final int newCapacity;
        public final int sizeAtRehash;
        public final double loadFactorBefore;
        public final double loadFactorAfter;

        public RehashRecord(int rehashIndex, int oldCapacity, int newCapacity, int sizeAtRehash) {
            this.rehashIndex = rehashIndex;
            this.oldCapacity = oldCapacity;
            this.newCapacity = newCapacity;
            this.sizeAtRehash = sizeAtRehash;
            this.loadFactorBefore = round4((double) sizeAtRehash / oldCapacity);
            this.loadFactorAfter = round4((double) sizeAtRehash / newCapacity);
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("rehashIndex", rehashIndex);
            map.put("oldCapacity", oldCapacity);
            map.put("newCapacity", newCapacity);
            map.put("sizeAtRehash", sizeAtRehash);
            map.put("loadFactorBefore", loadFactorBefore);
            map.put("loadFactorAfter", loadFactorAfter);
            return map;
        }
    }
}
