package stockflow.members.m4;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.Product;

/**
 * Custom Binary Min Heap ordered by (stock ASC, sku ASC).
 * Uses a custom separate-chaining SkuIndexMap (no java.util.HashMap, no java.util.PriorityQueue)
 * to support O(log n) update(sku) and remove(sku), O(1) peek(), and non-destructive O(k log k) getTopK(k).
 *
 * Member: M4 - Phung Anh Khoi (25110244)
 */
public class StockMinHeap {
    private static final int INITIAL_CAPACITY = 16;

    private Product[] heap;
    private int size;
    private final SkuIndexMap indexMap;

    public StockMinHeap() {
        this(INITIAL_CAPACITY);
    }

    public StockMinHeap(int initialCapacity) {
        int cap = Math.max(4, initialCapacity);
        this.heap = new Product[cap];
        this.size = 0;
        this.indexMap = new SkuIndexMap(cap * 2);
    }

    private static int compareProducts(Product a, Product b) {
        int stockCmp = Integer.compare(a.getStock(), b.getStock());
        if (stockCmp != 0) {
            return stockCmp;
        }
        return a.getSku().compareTo(b.getSku());
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        Arrays.fill(heap, 0, size, null);
        size = 0;
        indexMap.clear();
    }

    public Product peek() {
        return size == 0 ? null : heap[0];
    }

    /**
     * Inserts a product (or updates its position if the SKU already exists) in O(log n).
     */
    public void insert(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Sản phẩm không được null.");
        }
        String key = normalizeKey(product.getSku());
        int existingIdx = indexMap.get(key);
        if (existingIdx != -1) {
            heap[existingIdx] = product;
            siftUp(existingIdx);
            siftDown(indexMap.get(key));
            return;
        }
        ensureCapacity(size + 1);
        heap[size] = product;
        indexMap.put(key, size);
        siftUp(size);
        size++;
    }

    /**
     * Removes and returns the minimum-stock product in O(log n).
     */
    public Product extractMin() {
        if (size == 0) {
            return null;
        }
        Product min = heap[0];
        String minKey = normalizeKey(min.getSku());
        indexMap.remove(minKey);

        size--;
        if (size > 0) {
            Product last = heap[size];
            heap[0] = last;
            heap[size] = null;
            indexMap.put(normalizeKey(last.getSku()), 0);
            siftDown(0);
        } else {
            heap[0] = null;
        }
        return min;
    }

    /**
     * Updates a product's position in O(log n) after its stock changes.
     */
    public boolean update(Product product) {
        if (product == null) {
            return false;
        }
        String key = normalizeKey(product.getSku());
        int idx = indexMap.get(key);
        if (idx == -1) {
            return false;
        }
        heap[idx] = product;
        siftUp(idx);
        int afterUp = indexMap.get(key);
        if (afterUp != -1) {
            siftDown(afterUp);
        }
        return true;
    }

    /**
     * Removes a product by SKU in O(log n).
     */
    public boolean remove(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            return false;
        }
        String key = normalizeKey(sku);
        int idx = indexMap.get(key);
        if (idx == -1) {
            return false;
        }
        indexMap.remove(key);
        size--;
        if (idx == size) {
            heap[size] = null;
            return true;
        }
        Product last = heap[size];
        heap[idx] = last;
        heap[size] = null;
        String lastKey = normalizeKey(last.getSku());
        indexMap.put(lastKey, idx);
        siftUp(idx);
        int afterUp = indexMap.get(lastKey);
        if (afterUp != -1) {
            siftDown(afterUp);
        }
        return true;
    }

    /**
     * Returns Top K products with lowest stock in ascending (stock, sku) order
     * WITHOUT modifying or copying the main heap. Runs in O(k log k) time.
     */
    public List<Product> getTopK(int k) {
        int limit = Math.min(Math.max(0, k), size);
        List<Product> result = new ArrayList<>(limit);
        if (limit == 0) {
            return result;
        }
        // Auxiliary min-heap of indices into the main heap (at most 2*k + 1 elements)
        int[] aux = new int[limit * 2 + 2];
        int auxSize = 0;

        aux[auxSize++] = 0; // start from root
        while (auxSize > 0 && result.size() < limit) {
            int bestMainIdx = aux[0];
            auxSize--;
            if (auxSize > 0) {
                aux[0] = aux[auxSize];
                auxSiftDown(aux, auxSize, 0);
            }
            result.add(heap[bestMainIdx]);

            int left = bestMainIdx * 2 + 1;
            int right = bestMainIdx * 2 + 2;
            if (left < size) {
                aux[auxSize] = left;
                auxSiftUp(aux, auxSize);
                auxSize++;
            }
            if (right < size) {
                aux[auxSize] = right;
                auxSiftUp(aux, auxSize);
                auxSize++;
            }
        }
        return result;
    }

    private void auxSiftUp(int[] aux, int idx) {
        while (idx > 0) {
            int parent = (idx - 1) / 2;
            if (compareProducts(heap[aux[idx]], heap[aux[parent]]) < 0) {
                int tmp = aux[idx];
                aux[idx] = aux[parent];
                aux[parent] = tmp;
                idx = parent;
            } else {
                break;
            }
        }
    }

    private void auxSiftDown(int[] aux, int auxSize, int idx) {
        while (true) {
            int left = idx * 2 + 1;
            int right = idx * 2 + 2;
            int smallest = idx;
            if (left < auxSize && compareProducts(heap[aux[left]], heap[aux[smallest]]) < 0) {
                smallest = left;
            }
            if (right < auxSize && compareProducts(heap[aux[right]], heap[aux[smallest]]) < 0) {
                smallest = right;
            }
            if (smallest == idx) {
                break;
            }
            int tmp = aux[idx];
            aux[idx] = aux[smallest];
            aux[smallest] = tmp;
            idx = smallest;
        }
    }

    private void siftUp(int idx) {
        while (idx > 0) {
            int parent = (idx - 1) / 2;
            if (compareProducts(heap[idx], heap[parent]) < 0) {
                swap(idx, parent);
                idx = parent;
            } else {
                break;
            }
        }
    }

    private void siftDown(int idx) {
        while (true) {
            int left = idx * 2 + 1;
            int right = idx * 2 + 2;
            int smallest = idx;
            if (left < size && compareProducts(heap[left], heap[smallest]) < 0) {
                smallest = left;
            }
            if (right < size && compareProducts(heap[right], heap[smallest]) < 0) {
                smallest = right;
            }
            if (smallest == idx) {
                break;
            }
            swap(idx, smallest);
            idx = smallest;
        }
    }

    private void swap(int i, int j) {
        Product temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
        indexMap.put(normalizeKey(heap[i].getSku()), i);
        indexMap.put(normalizeKey(heap[j].getSku()), j);
    }

    private void ensureCapacity(int minCapacity) {
        if (minCapacity <= heap.length) {
            return;
        }
        int newCap = Math.max(heap.length * 2, minCapacity);
        heap = Arrays.copyOf(heap, newCap);
    }

    private static String normalizeKey(String sku) {
        return sku.trim().toUpperCase();
    }

    /**
     * Checks both the min-heap parent<=child invariant and indexMap accuracy.
     */
    public boolean isValidMinHeap() {
        if (indexMap.size() != size) {
            return false;
        }
        for (int i = 0; i < size; i++) {
            if (indexMap.get(normalizeKey(heap[i].getSku())) != i) {
                return false;
            }
            int left = i * 2 + 1;
            int right = i * 2 + 2;
            if (left < size && compareProducts(heap[i], heap[left]) > 0) {
                return false;
            }
            if (right < size && compareProducts(heap[i], heap[right]) > 0) {
                return false;
            }
        }
        return true;
    }

    public Map<String, Object> getSnapshot(int maxNodes) {
        int limit = Math.min(Math.max(1, maxNodes), size);
        List<Map<String, Object>> nodes = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            Product p = heap[i];
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("index", i);
            item.put("sku", p.getSku());
            item.put("name", p.getName());
            item.put("stock", p.getStock());
            item.put("reorderLevel", p.getReorderLevel());
            item.put("status", p.getStatus().getCode());
            item.put("price", p.getPrice());
            nodes.add(item);
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("size", size);
        snapshot.put("isValid", isValidMinHeap());
        snapshot.put("minProduct", size == 0 ? null : heap[0].toMap());
        snapshot.put("nodes", nodes);
        return snapshot;
    }

    /**
     * Internal custom separate-chaining hash map (String -> int index) so StockMinHeap
     * achieves O(log n) update/remove without depending on java.util.HashMap.
     */
    private static final class SkuIndexMap {
        private static final class Entry {
            final String key;
            int index;
            Entry next;

            Entry(String key, int index, Entry next) {
                this.key = key;
                this.index = index;
                this.next = next;
            }
        }

        private Entry[] buckets;
        private int count;

        SkuIndexMap(int initialCapacity) {
            this.buckets = new Entry[Math.max(8, initialCapacity)];
            this.count = 0;
        }

        private static long hash(String key) {
            long h = 5381L;
            for (int i = 0; i < key.length(); i++) {
                h = ((h << 5) + h) + key.charAt(i);
            }
            return h & 0x7FFFFFFFFFFFFFFFL;
        }

        int size() {
            return count;
        }

        void clear() {
            Arrays.fill(buckets, null);
            count = 0;
        }

        int get(String key) {
            int idx = (int) (hash(key) % buckets.length);
            Entry curr = buckets[idx];
            while (curr != null) {
                if (curr.key.equals(key)) {
                    return curr.index;
                }
                curr = curr.next;
            }
            return -1;
        }

        void put(String key, int heapIndex) {
            if ((double) (count + 1) / buckets.length > 0.75) {
                rehash(buckets.length * 2 + 1);
            }
            int idx = (int) (hash(key) % buckets.length);
            Entry curr = buckets[idx];
            while (curr != null) {
                if (curr.key.equals(key)) {
                    curr.index = heapIndex;
                    return;
                }
                curr = curr.next;
            }
            buckets[idx] = new Entry(key, heapIndex, buckets[idx]);
            count++;
        }

        void remove(String key) {
            int idx = (int) (hash(key) % buckets.length);
            Entry prev = null;
            Entry curr = buckets[idx];
            while (curr != null) {
                if (curr.key.equals(key)) {
                    if (prev == null) {
                        buckets[idx] = curr.next;
                    } else {
                        prev.next = curr.next;
                    }
                    count--;
                    return;
                }
                prev = curr;
                curr = curr.next;
            }
        }

        private void rehash(int newCap) {
            Entry[] old = buckets;
            Entry[] nextBuckets = new Entry[newCap];
            for (Entry head : old) {
                Entry curr = head;
                while (curr != null) {
                    Entry next = curr.next;
                    int newIdx = (int) (hash(curr.key) % newCap);
                    curr.next = nextBuckets[newIdx];
                    nextBuckets[newIdx] = curr;
                    curr = next;
                }
            }
            buckets = nextBuckets;
        }
    }
}
