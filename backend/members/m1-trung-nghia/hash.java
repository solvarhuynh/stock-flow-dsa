package stockflow.members.m1;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

// Bảng băm nối chuỗi (Separate Chaining): tra SKU trung bình O(1), xấu nhất O(n).
// Khi hệ số tải vượt ngưỡng (mặc định 0,75), bảng tự băm lại sang sức chứa là số nguyên tố.
public class hash {
    public static final int DEFAULT_INITIAL_CAPACITY = 16;
    public static final double DEFAULT_LOAD_FACTOR_THRESHOLD = 0.75;
    Entry[] buckets;
    int size;
    final double loadFactorThreshold;
    int rehashCount;
    hash_view.RehashRecord lastRehash;

    public hash() {
        this(DEFAULT_INITIAL_CAPACITY, DEFAULT_LOAD_FACTOR_THRESHOLD);
    }

    public hash(int initialCapacity, double loadFactorThreshold) {
        if (loadFactorThreshold <= 0.0) {
            throw new IllegalArgumentException("Load factor threshold phải lớn hơn 0.");
        }
        this.buckets = new Entry[Math.max(4, initialCapacity)];
        this.loadFactorThreshold = loadFactorThreshold;
    }

    // SKU được chuẩn hóa trim + viết hoa để "sf-01" và "SF-01" là cùng một khóa.
    public static String normalizeKey(String sku) {
        return sku == null ? "" : sku.trim().toUpperCase();
    }

    // Hàm băm djb2: h = h * 33 + ký tự, viết thành (h << 5) + h; sau đó bỏ bit dấu.
    public static long computeHash(String key) {
        long h = 5381L;
        for (int i = 0; i < key.length(); i++) {
            h = ((h << 5) + h) + key.charAt(i);
        }
        return h & 0x7FFFFFFFFFFFFFFFL;
    }

    int bucketIndexFor(long hash, int capacity) {
        return (int) (hash % capacity);
    }

    private static void validateProductKey(product product) {
        if (product == null || product.getSku() == null || product.getSku().trim().isEmpty()) {
            throw new IllegalArgumentException("SKU không được rỗng.");
        }
    }

    private Entry findEntry(String key) {
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        for (Entry current = buckets[idx]; current != null; current = current.next) {
            if (current.key.equals(key)) {
                return current;
            }
        }
        return null;
    }

    public product get(String sku) {
        Entry found = findEntry(normalizeKey(sku));
        return found == null ? null : found.value;
    }

    public boolean containsKey(String sku) {
        return get(sku) != null;
    }

    // Trả false nếu SKU đã tồn tại; dùng khi tạo mới để không ghi đè âm thầm.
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
        if (found == null) {
            return false;
        }
        found.value = item;
        return true;
    }

    // Trả sản phẩm cũ nếu ghi đè cùng khóa, ngược lại trả null.
    public product put(product product) {
        validateProductKey(product);
        String key = normalizeKey(product.getSku());
        Entry existing = findEntry(key);
        if (existing != null) {
            product previous = existing.value;
            existing.value = product;
            return previous;
        }
        if ((double) (size + 1) / buckets.length > loadFactorThreshold) {
            rehash(nextPrime(buckets.length * 2 + 1));
        }
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        buckets[idx] = new Entry(key, product, buckets[idx]);
        size++;
        return null;
    }

    public product remove(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            return null;
        }
        String key = normalizeKey(sku);
        int idx = bucketIndexFor(computeHash(key), buckets.length);
        Entry previous = null;
        Entry current = buckets[idx];
        while (current != null) {
            if (current.key.equals(key)) {
                if (previous == null) {
                    buckets[idx] = current.next;
                } else {
                    previous.next = current.next;
                }
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    // Tạo mảng bucket mới rồi rải lại từng nút theo chỉ số mới. Một lần rehash là O(n).
    private void rehash(int newCapacity) {
        int oldCapacity = buckets.length;
        Entry[] newBuckets = new Entry[newCapacity];
        for (Entry head : buckets) {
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
        lastRehash = new hash_view.RehashRecord(rehashCount, oldCapacity, newCapacity, size);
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
    public boolean isEmpty() { return size == 0; }
    public double loadFactor() { return (double) size / buckets.length; }
    public double getLoadFactorThreshold() { return loadFactorThreshold; }
    public int getRehashCount() { return rehashCount; }
    public hash_view.RehashRecord getLastRehash() { return lastRehash; }

    public List<product> values() {
        List<product> result = new ArrayList<>(size);
        for (Entry head : buckets) {
            for (Entry current = head; current != null; current = current.next) {
                result.add(current.value);
            }
        }
        return result;
    }

    // Trace, thống kê và snapshot đọc trên đúng bảng này nhưng không làm thay đổi dữ liệu.
    public hash_view.LookupResult getWithTrace(String sku) { return new hash_view(this).getWithTrace(sku); }
    public int getCollisionBucketsCount() { return new hash_view(this).getCollisionBucketsCount(); }
    public int getCollisionEntriesCount() { return new hash_view(this).getCollisionEntriesCount(); }
    public int getMaxChainLength() { return new hash_view(this).getMaxChainLength(); }
    public double getAverageNonEmptyChainLength() { return new hash_view(this).getAverageNonEmptyChainLength(); }
    public int getUsedBucketsCount() { return new hash_view(this).getUsedBucketsCount(); }
    public Map<String, Integer> getChainLengthDistribution() { return new hash_view(this).getChainLengthDistribution(); }
    public Map<String, Object> getSnapshot(int limit, String focusSku) { return new hash_view(this).getSnapshot(limit, focusSku); }
    public Map<String, Object> getFullSnapshot() { return getSnapshot(buckets.length, ""); }

    // Một nút trong chuỗi liên kết của bucket.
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
}
