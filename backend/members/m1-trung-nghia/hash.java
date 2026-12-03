package stockflow.members.m1;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

// Chaining: tra SKU O(1) trung bình, thêm, xóa và rehash theo số nguyên tố.
public class hash {
    public static final int DEFAULT_INITIAL_CAPACITY = 16;
    public static final double DEFAULT_LOAD_FACTOR_THRESHOLD = 0.75;
    Entry[] buckets;
    int size;
    final double loadFactorThreshold;
    int rehashCount;
    RehashRecord lastRehash;

    public hash() {
        this(DEFAULT_INITIAL_CAPACITY, DEFAULT_LOAD_FACTOR_THRESHOLD);
    }

    public hash(int initialCapacity, double loadFactorThreshold) {
        if (loadFactorThreshold <= 0.0) {
            throw new IllegalArgumentException("Load factor threshold phải lớn hơn 0.");
        }
        int cap = Math.max(4, initialCapacity);
        this.buckets = new Entry[cap];
        this.loadFactorThreshold = loadFactorThreshold;
    }

    public static String normalizeKey(String sku) { return sku == null ? "" : sku.trim().toUpperCase(); }

    public static long computeHash(String key) {
        long hash = 5381L;
        for (int i = 0; i < key.length(); i++) {
            hash = ((hash << 5) + hash) + key.charAt(i);
        }
        return hash & 0x7FFFFFFFFFFFFFFFL;
    }

    int bucketIndexFor(long hash, int capacity) { return (int) (hash % capacity); }

    public boolean insertIfAbsent(product product) {
        validateProductKey(product);
        String key = normalizeKey(product.getSku());
        if (containsKey(key)) {
            return false;
        }
        put(product);
        return true;
    }

    public boolean update(product item) {
        validateProductKey(item);
        Entry found = findEntry(normalizeKey(item.getSku()));
        if (found == null) return false;
        found.value = item;
        return true;
    }

    public product put(product product) {
        validateProductKey(product);
        String key = normalizeKey(product.getSku());
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        Entry existing = findEntry(key);
        if (existing != null) {
            product previous = existing.value;
            existing.value = product;
            return previous;
        }
        if ((double) (size + 1) / buckets.length > loadFactorThreshold) {
            rehash(nextPrime(buckets.length * 2 + 1));
            idx = bucketIndexFor(computeHash(key), buckets.length);
        }
        buckets[idx] = new Entry(key, product, buckets[idx]);
        size++;
        return null;
    }

    private static void validateProductKey(product product) {
        if (product == null || product.getSku() == null || product.getSku().trim().isEmpty()) {
            throw new IllegalArgumentException("SKU không được rỗng.");
        }
    }

    public product get(String sku) {
        Entry found = findEntry(normalizeKey(sku));
        return found == null ? null : found.value;
    }

    private Entry findEntry(String key) {
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        for (Entry current = buckets[idx]; current != null; current = current.next) {
            if (current.key.equals(key)) return current;
        }
        return null;
    }

    public boolean containsKey(String sku) { return get(sku) != null; }

    public product remove(String sku) {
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

    public int size() { return size; }
    public int capacity() { return buckets.length; }
    public double getLoadFactorThreshold() { return loadFactorThreshold; }
    public boolean isEmpty() { return size == 0; }
    public double loadFactor() { return (double) size / buckets.length; }
    public int getRehashCount() { return rehashCount; }
    public RehashRecord getLastRehash() { return lastRehash; }

    public List<product> values() {
        List<product> result = new ArrayList<>(size);
        for (Entry head : buckets) {
            Entry current = head;
            while (current != null) {
                result.add(current.value);
                current = current.next;
            }
        }
        return result;
    }

    public Map<String, Object> getFullSnapshot() { return getSnapshot(buckets.length, ""); }
    public LookupResult getWithTrace(String sku) { return new hash_view(this).getWithTrace(sku); }
    public int getCollisionBucketsCount() { return new hash_view(this).getCollisionBucketsCount(); }
    public int getCollisionEntriesCount() { return new hash_view(this).getCollisionEntriesCount(); }
    public int getMaxChainLength() { return new hash_view(this).getMaxChainLength(); }
    public double getAverageNonEmptyChainLength() { return new hash_view(this).getAverageNonEmptyChainLength(); }
    public int getUsedBucketsCount() { return new hash_view(this).getUsedBucketsCount(); }
    public Map<String, Integer> getChainLengthDistribution() { return new hash_view(this).getChainLengthDistribution(); }
    public Map<String, Object> getSnapshot(int limit, String focusSku) { return new hash_view(this).getSnapshot(limit, focusSku); }

    static final class Entry {
        final String key;
        product value;
        Entry next;

        Entry(String key, product value, Entry next) {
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
        public final product product;
        public final LookupTrace trace;

        public LookupResult(product product, LookupTrace trace) {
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
            this.loadFactorBefore = hash_view.round4((double) sizeAtRehash / oldCapacity);
            this.loadFactorAfter = hash_view.round4((double) sizeAtRehash / newCapacity);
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
