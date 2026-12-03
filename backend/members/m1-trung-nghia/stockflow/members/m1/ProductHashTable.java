package stockflow.members.m1;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.Product;

/**
 * Custom Separate Chaining Hash Table for O(1) average product lookup by SKU.
 * Built without java.util.HashMap.
 *
 * Member: M1 - Huynh Trung Nghia (24133903)
 */
public class ProductHashTable {
    public static final int DEFAULT_INITIAL_CAPACITY = 16;
    public static final double DEFAULT_LOAD_FACTOR_THRESHOLD = 0.75;

    private static final class Entry {
        final String key;
        Product value;
        Entry next;

        Entry(String key, Product value, Entry next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    public static final class LookupTrace {
        public final String input;
        public final String hashValue;
        public final int bucketIndex;
        public final int bucketSize;
        public final int comparisons;
        public final double elapsedMs;
        public final String complexity;
        public final boolean found;

        public LookupTrace(
                String input,
                String hashValue,
                int bucketIndex,
                int bucketSize,
                int comparisons,
                double elapsedMs,
                boolean found) {
            this.input = input;
            this.hashValue = hashValue;
            this.bucketIndex = bucketIndex;
            this.bucketSize = bucketSize;
            this.comparisons = comparisons;
            this.elapsedMs = elapsedMs;
            this.complexity = "O(1) trung bình";
            this.found = found;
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
        public final Product product;
        public final LookupTrace trace;

        public LookupResult(Product product, LookupTrace trace) {
            this.product = product;
            this.trace = trace;
        }
    }

    private Entry[] buckets;
    private int size;
    private final double loadFactorThreshold;
    private int rehashCount;

    public ProductHashTable() {
        this(DEFAULT_INITIAL_CAPACITY, DEFAULT_LOAD_FACTOR_THRESHOLD);
    }

    public ProductHashTable(int initialCapacity, double loadFactorThreshold) {
        int cap = Math.max(4, initialCapacity);
        this.buckets = new Entry[cap];
        this.size = 0;
        this.loadFactorThreshold = loadFactorThreshold;
        this.rehashCount = 0;
    }

    /**
     * Normalizes SKU key (trimmed uppercase) so lookup is case-insensitive and consistent.
     */
    public static String normalizeKey(String sku) {
        return sku == null ? "" : sku.trim().toUpperCase();
    }

    /**
     * Custom 63-bit non-negative djb2 hash function.
     * Returns a non-negative long so (hashValue % capacity) directly gives the bucket index.
     */
    public static long computeHash(String key) {
        long hash = 5381L;
        for (int i = 0; i < key.length(); i++) {
            hash = ((hash << 5) + hash) + key.charAt(i);
        }
        return hash & 0x7FFFFFFFFFFFFFFFL;
    }

    private int bucketIndexFor(long hash, int capacity) {
        return (int) (hash % capacity);
    }

    /**
     * Inserts or updates a product keyed by its normalized SKU.
     * Triggers rehash when (size + 1) / capacity exceeds loadFactorThreshold.
     */
    public Product put(Product product) {
        if (product == null || product.getSku() == null || product.getSku().trim().isEmpty()) {
            throw new IllegalArgumentException("SKU không được rỗng.");
        }
        String key = normalizeKey(product.getSku());
        if ((double) (size + 1) / buckets.length > loadFactorThreshold) {
            rehash(buckets.length * 2 + 1);
        }
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        Entry current = buckets[idx];
        while (current != null) {
            if (current.key.equals(key)) {
                Product previous = current.value;
                current.value = product;
                return previous;
            }
            current = current.next;
        }
        buckets[idx] = new Entry(key, product, buckets[idx]);
        size++;
        return null;
    }

    /**
     * Average O(1) lookup by SKU.
     */
    public Product get(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            return null;
        }
        String key = normalizeKey(sku);
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        Entry current = buckets[idx];
        while (current != null) {
            if (current.key.equals(key)) {
                return current.value;
            }
            current = current.next;
        }
        return null;
    }

    /**
     * Lookup by SKU that also records hash value, bucket index, comparisons, and elapsed time.
     */
    public LookupResult getWithTrace(String sku) {
        String key = normalizeKey(sku);
        long startNs = System.nanoTime();
        long hash = computeHash(key);
        int idx = bucketIndexFor(hash, buckets.length);
        Entry current = buckets[idx];
        int comparisons = 0;
        int chainLength = 0;
        Product found = null;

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
                Long.toString(hash),
                idx,
                chainLength,
                comparisons,
                Math.round(elapsedMs * 10000.0) / 10000.0,
                found != null);
        return new LookupResult(found, trace);
    }

    public boolean containsKey(String sku) {
        return get(sku) != null;
    }

    /**
     * Removes a product by SKU in O(1) average time.
     */
    public Product remove(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            return null;
        }
        String key = normalizeKey(sku);
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        Entry prev = null;
        Entry current = buckets[idx];
        while (current != null) {
            if (current.key.equals(key)) {
                if (prev == null) {
                    buckets[idx] = current.next;
                } else {
                    prev.next = current.next;
                }
                size--;
                return current.value;
            }
            prev = current;
            current = current.next;
        }
        return null;
    }

    private void rehash(int newCapacity) {
        Entry[] oldBuckets = buckets;
        Entry[] newBuckets = new Entry[newCapacity];
        for (Entry head : oldBuckets) {
            Entry current = head;
            while (current != null) {
                Entry next = current.next;
                int newIdx = bucketIndexFor(computeHash(current.key), newCapacity);
                current.next = newBuckets[newIdx];
                newBuckets[newIdx] = current;
                current = next;
            }
        }
        buckets = newBuckets;
        rehashCount++;
    }

    public void clear() {
        buckets = new Entry[DEFAULT_INITIAL_CAPACITY];
        size = 0;
        rehashCount = 0;
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return buckets.length;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public double loadFactor() {
        return (double) size / buckets.length;
    }

    public int getRehashCount() {
        return rehashCount;
    }

    public int getCollisionBucketsCount() {
        int count = 0;
        for (Entry head : buckets) {
            if (head != null && head.next != null) {
                count++;
            }
        }
        return count;
    }

    public int getCollisionEntriesCount() {
        int collisions = 0;
        for (Entry head : buckets) {
            int len = 0;
            Entry current = head;
            while (current != null) {
                len++;
                current = current.next;
            }
            if (len > 1) {
                collisions += (len - 1);
            }
        }
        return collisions;
    }

    public int getMaxChainLength() {
        int max = 0;
        for (Entry head : buckets) {
            int len = 0;
            Entry current = head;
            while (current != null) {
                len++;
                current = current.next;
            }
            if (len > max) {
                max = len;
            }
        }
        return max;
    }

    public int getUsedBucketsCount() {
        int used = 0;
        for (Entry head : buckets) {
            if (head != null) {
                used++;
            }
        }
        return used;
    }

    public List<Product> values() {
        List<Product> result = new ArrayList<>(size);
        for (Entry head : buckets) {
            Entry current = head;
            while (current != null) {
                result.add(current.value);
                current = current.next;
            }
        }
        return result;
    }

    /**
     * Returns bucket snapshot for the Hash Table visualizer, prioritizing the focused SKU's bucket
     * and buckets containing collisions so the user can inspect collision chaining directly.
     */
    public Map<String, Object> getSnapshot(int limit, String focusSku) {
        int safeLimit = Math.max(1, Math.min(limit, 64));
        List<Integer> selectedIndices = new ArrayList<>();
        int focusBucket = -1;

        if (focusSku != null && !focusSku.trim().isEmpty()) {
            String key = normalizeKey(focusSku);
            focusBucket = bucketIndexFor(computeHash(key), buckets.length);
            selectedIndices.add(focusBucket);
        }
        // First add some colliding buckets so collisions are visible
        for (int i = 0; i < buckets.length && selectedIndices.size() < safeLimit; i++) {
            if (i == focusBucket) {
                continue;
            }
            if (buckets[i] != null && buckets[i].next != null) {
                selectedIndices.add(i);
            }
        }
        // Then fill remaining slots with non-empty buckets (or empty if table is small)
        for (int i = 0; i < buckets.length && selectedIndices.size() < safeLimit; i++) {
            if (i == focusBucket || selectedIndices.contains(i)) {
                continue;
            }
            if (buckets[i] != null || buckets.length <= safeLimit) {
                selectedIndices.add(i);
            }
        }
        selectedIndices.sort(Integer::compareTo);

        List<Map<String, Object>> bucketViews = new ArrayList<>(selectedIndices.size());
        for (int idx : selectedIndices) {
            List<Map<String, Object>> entries = new ArrayList<>();
            Entry current = buckets[idx];
            while (current != null) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("sku", current.value.getSku());
                item.put("name", current.value.getName());
                item.put("price", current.value.getPrice());
                item.put("stock", current.value.getStock());
                entries.add(item);
                current = current.next;
            }
            Map<String, Object> bView = new LinkedHashMap<>();
            bView.put("index", idx);
            bView.put("collision", entries.size() > 1);
            bView.put("entries", entries);
            bucketViews.add(bView);
        }

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("size", size);
        snapshot.put("capacity", buckets.length);
        snapshot.put("loadFactor", Math.round(loadFactor() * 10000.0) / 10000.0);
        snapshot.put("loadFactorThreshold", loadFactorThreshold);
        snapshot.put("usedBuckets", getUsedBucketsCount());
        snapshot.put("collisionBuckets", getCollisionBucketsCount());
        snapshot.put("collisionEntries", getCollisionEntriesCount());
        snapshot.put("maxChainLength", getMaxChainLength());
        snapshot.put("rehashCount", rehashCount);
        snapshot.put("focusBucket", focusBucket);
        snapshot.put("buckets", bucketViews);
        return snapshot;
    }
}
