package stockflow.members.m1;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import stockflow.members.m1.hash.*;
import stockflow.shared.product;

// Thống kê và snapshot từ bảng băm thật; không tham gia lưu trữ sản phẩm.
public class hash_view {
    private final hash table;
    hash_view(hash table) { this.table = table; }

    public LookupResult getWithTrace(String sku) {
        String key = hash.normalizeKey(sku);
        long startNs = System.nanoTime();
        long hashValue = hash.computeHash(key);
        int idx = table.bucketIndexFor(hashValue, table.buckets.length);
        Entry current = table.buckets[idx];
        int comparisons = 0;
        int chainLength = 0;
        product found = null;

        while (current != null) {
            chainLength++;
            if (found == null) {
                comparisons++;
                if (current.key.equals(key)) {
                    found = current.value;
                }
            }
            current = current.next;
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        LookupTrace trace = new LookupTrace(
                key,
                Long.toString(hashValue),
                idx,
                chainLength,
                comparisons,
                round4(elapsedMs),
                found != null);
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
                collisions += (len - 1);
            }
        }
        return collisions;
    }

    public int getMaxChainLength() {
        int max = 0;
        for (Entry head : table.buckets) {
            int len = chainLength(head);
            if (len > max) {
                max = len;
            }
        }
        return max;
    }

    public double getAverageNonEmptyChainLength() {
        int used = getUsedBucketsCount();
        return used == 0 ? 0.0 : round4((double) table.size / used);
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

    public Map<String, Integer> getChainLengthDistribution() {
        Map<Integer, Integer> counts = new TreeMap<>();
        for (Entry head : table.buckets) {
            int len = chainLength(head);
            counts.put(len, counts.getOrDefault(len, 0) + 1);
        }
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            out.put(String.valueOf(e.getKey()), e.getValue());
        }
        return out;
    }

    private static int chainLength(Entry head) {
        int len = 0;
        Entry current = head;
        while (current != null) {
            len++;
            current = current.next;
        }
        return len;
    }

    public Map<String, Object> getSnapshot(int limit, String focusSku) {
        int safeLimit = Math.max(1, Math.min(limit, 64));
        List<Integer> selectedIndices = new ArrayList<>();
        int focusBucket = -1;

        if (focusSku != null && !focusSku.trim().isEmpty()) {
            String key = hash.normalizeKey(focusSku);
            focusBucket = table.bucketIndexFor(hash.computeHash(key), table.buckets.length);
            selectedIndices.add(focusBucket);
        }

        if (table.buckets.length <= safeLimit) {
            for (int i = 0; i < table.buckets.length; i++) {
                if (!selectedIndices.contains(i)) {
                    selectedIndices.add(i);
                }
            }
        } else {
            // Prioritize colliding buckets so collisions are always visible on large tables
            for (int i = 0; i < table.buckets.length && selectedIndices.size() < safeLimit; i++) {
                if (i != focusBucket && table.buckets[i] != null && table.buckets[i].next != null) {
                    selectedIndices.add(i);
                }
            }
            for (int i = 0; i < table.buckets.length && selectedIndices.size() < safeLimit; i++) {
                if (i != focusBucket && !selectedIndices.contains(i) && table.buckets[i] != null) {
                    selectedIndices.add(i);
                }
            }
        }
        selectedIndices.sort(Integer::compareTo);
        List<Map<String, Object>> bucketViews = new ArrayList<>(selectedIndices.size());
        for (int idx : selectedIndices) {
            List<Map<String, Object>> entries = new ArrayList<>();
            Entry current = table.buckets[idx];
            while (current != null) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("sku", current.value.getSku());
                item.put("name", current.value.getName());
                item.put("price", current.value.getPrice());
                item.put("stock", current.value.getStock());
                item.put("hashValue", Long.toString(hash.computeHash(current.key)));
                entries.add(item);
                current = current.next;
            }
            Map<String, Object> bView = new LinkedHashMap<>();
            bView.put("index", idx);
            bView.put("chainLength", entries.size());
            bView.put("collision", entries.size() > 1);
            bView.put("entries", entries);
            bucketViews.add(bView);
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
        snapshot.put("buckets", bucketViews);
        return snapshot;
    }

    static double round4(double v) { return Math.round(v * 10_000.0) / 10_000.0; }
}
