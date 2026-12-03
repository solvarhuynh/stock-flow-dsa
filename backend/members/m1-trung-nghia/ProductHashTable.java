package stockflow.members.m1;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import stockflow.shared.Product;

/**
 * Custom Separate Chaining Hash Table for O(1) average product lookup by SKU.
 * Built without java.util.HashMap.
 *
 * Features:
 * - Custom 63-bit djb2 hash function
 * - Separate chaining collision resolution
 * - Dynamic resizing & rehashing when load factor exceeds threshold
 * - Strict duplicate SKU check (insertIfAbsent) and explicit update
 * - Detailed collision, chain-length distribution, and before/after rehash metrics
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
            this.complexity = "O(1) trung bình (O(n) xấu nhất)";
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

    public static final class RehashRecord {
        public final int rehashIndex;
        public final int oldCapacity;
        public final int newCapacity;
        public final int sizeAtRehash;
        public final double loadFactorBefore;
        public final double loadFactorAfter;

        public RehashRecord(
                int rehashIndex,
                int oldCapacity,
                int newCapacity,
                int sizeAtRehash) {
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

    private Entry[] buckets;
    private int size;
    private final double loadFactorThreshold;
    private int rehashCount;
    private RehashRecord lastRehash;

    public ProductHashTable() {
        this(DEFAULT_INITIAL_CAPACITY, DEFAULT_LOAD_FACTOR_THRESHOLD);
    }

    public ProductHashTable(int initialCapacity, double loadFactorThreshold) {
        if (loadFactorThreshold <= 0.0) {
            throw new IllegalArgumentException("Load factor threshold phải lớn hơn 0.");
        }
        int cap = Math.max(4, initialCapacity);
        this.buckets = new Entry[cap];
        this.size = 0;
        this.loadFactorThreshold = loadFactorThreshold;
        this.rehashCount = 0;
        this.lastRehash = null;
    }

    /**
     * Normalizes SKU key (trimmed uppercase) so lookup is case-insensitive and consistent.
     */
    public static String normalizeKey(String sku) {
        return sku == null ? "" : sku.trim().toUpperCase();
    }

    /**
     * Custom 63-bit non-negative djb2 hash function.
     * Non-negative output guarantees (hash % capacity) directly yields a valid bucket index.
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
     * Inserts a new product ONLY if its SKU does not already exist.
     * Returns true if inserted, false if duplicate SKU already exists.
     */
    public boolean insertIfAbsent(Product product) {
        validateProductKey(product);
        String key = normalizeKey(product.getSku());
        if (containsKey(key)) {
            return false;
        }
        put(product);
        return true;
    }

    /**
     * Updates an existing product by SKU. Returns true if found and updated, false otherwise.
     */
    public boolean update(Product product) {
        validateProductKey(product);
        String key = normalizeKey(product.getSku());
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        Entry current = buckets[idx];
        while (current != null) {
            if (current.key.equals(key)) {
                current.value = product;
                return true;
            }
            current = current.next;
        }
        return false;
    }

    /**
     * Inserts or replaces a product keyed by its normalized SKU.
     * Automatically expands capacity and rehashes when (size + 1) / capacity > loadFactorThreshold.
     */
    public Product put(Product product) {
        validateProductKey(product);
        String key = normalizeKey(product.getSku());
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
        if ((double) (size + 1) / buckets.length > loadFactorThreshold) {
            rehash(nextPrime(buckets.length * 2 + 1));
            idx = bucketIndexFor(computeHash(key), buckets.length);
        }
        buckets[idx] = new Entry(key, product, buckets[idx]);
        size++;
        return null;
    }

    private static void validateProductKey(Product product) {
        if (product == null || product.getSku() == null || product.getSku().trim().isEmpty()) {
            throw new IllegalArgumentException("SKU không được rỗng.");
        }
    }

    /**
     * Average O(1) lookup by SKU; worst-case O(n) if all keys collide into one bucket.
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
     * Lookup by SKU that also records hash value, bucket index, chain length, comparisons, and latency.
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
                round4(elapsedMs),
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

    /**
     * Reallocates bucket array and re-distributes all entries in O(n) time.
     */
    private void rehash(int newCapacity) {
        int oldCapacity = buckets.length;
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
        lastRehash = new RehashRecord(rehashCount, oldCapacity, newCapacity, size);
    }

    /**
     * Picks the smallest prime >= target so capacity is coprime with djb2's multiplier (33)
     * and decimal SKU patterns, reducing bucket clustering.
     */
    private static int nextPrime(int target) {
        int candidate = Math.max(5, target % 2 == 0 ? target + 1 : target);
        while (!isPrime(candidate)) {
            candidate += 2;
        }
        return candidate;
    }

    private static boolean isPrime(int n) {
        if (n < 2) return false;
        if (n % 2 == 0) return n == 2;
        for (int d = 3; (long) d * d <= n; d += 2) {
            if (n % d == 0) return false;
        }
        return true;
    }

    public void clear() {
        buckets = new Entry[DEFAULT_INITIAL_CAPACITY];
        size = 0;
        rehashCount = 0;
        lastRehash = null;
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return buckets.length;
    }

    public double getLoadFactorThreshold() {
        return loadFactorThreshold;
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

    public RehashRecord getLastRehash() {
        return lastRehash;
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
            int len = chainLength(head);
            if (len > 1) {
                collisions += (len - 1);
            }
        }
        return collisions;
    }

    public int getMaxChainLength() {
        int max = 0;
        for (Entry head : buckets) {
            int len = chainLength(head);
            if (len > max) {
                max = len;
            }
        }
        return max;
    }

    public double getAverageNonEmptyChainLength() {
        int used = getUsedBucketsCount();
        return used == 0 ? 0.0 : round4((double) size / used);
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

    /**
     * Returns bucket chain-length histogram: chainLength -> number of buckets.
     */
    public Map<String, Integer> getChainLengthDistribution() {
        Map<Integer, Integer> counts = new TreeMap<>();
        for (Entry head : buckets) {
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
     * Captures all buckets (for small tables such as the before/after rehash inspector).
     */
    public Map<String, Object> getFullSnapshot() {
        return getSnapshot(buckets.length, "");
    }

    /**
     * Returns bucket snapshot for the Hash Table visualizer, prioritizing the focused SKU's bucket
     * and buckets containing collisions so collision chaining is directly inspectable.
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

        if (buckets.length <= safeLimit) {
            for (int i = 0; i < buckets.length; i++) {
                if (!selectedIndices.contains(i)) {
                    selectedIndices.add(i);
                }
            }
        } else {
            // Prioritize colliding buckets so collisions are always visible on large tables
            for (int i = 0; i < buckets.length && selectedIndices.size() < safeLimit; i++) {
                if (i != focusBucket && buckets[i] != null && buckets[i].next != null) {
                    selectedIndices.add(i);
                }
            }
            for (int i = 0; i < buckets.length && selectedIndices.size() < safeLimit; i++) {
                if (i != focusBucket && !selectedIndices.contains(i) && buckets[i] != null) {
                    selectedIndices.add(i);
                }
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
                item.put("hashValue", Long.toString(computeHash(current.key)));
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
        snapshot.put("size", size);
        snapshot.put("capacity", buckets.length);
        snapshot.put("loadFactor", round4(loadFactor()));
        snapshot.put("loadFactorThreshold", loadFactorThreshold);
        snapshot.put("usedBuckets", getUsedBucketsCount());
        snapshot.put("emptyBuckets", buckets.length - getUsedBucketsCount());
        snapshot.put("collisionBuckets", getCollisionBucketsCount());
        snapshot.put("collisionEntries", getCollisionEntriesCount());
        snapshot.put("maxChainLength", getMaxChainLength());
        snapshot.put("avgNonEmptyChainLength", getAverageNonEmptyChainLength());
        snapshot.put("chainDistribution", getChainLengthDistribution());
        snapshot.put("rehashCount", rehashCount);
        snapshot.put("lastRehash", lastRehash == null ? null : lastRehash.toMap());
        snapshot.put("focusBucket", focusBucket);
        snapshot.put("buckets", bucketViews);
        return snapshot;
    }

    private static double round4(double v) {
        return Math.round(v * 10_000.0) / 10_000.0;
    }
}
