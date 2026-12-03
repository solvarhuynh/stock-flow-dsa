package stockflow.members.m4;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

// Min Heap theo (tồn kho, SKU); cập nhật vị trí qua bảng chỉ số tự viết.
public class heap {
    static final int INITIAL_CAPACITY = 16;
    product[] heap;
    int size;
    final heap_index indexMap;

    public heap() {
        this(INITIAL_CAPACITY);
    }

    public heap(int initialCapacity) {
        int cap = Math.max(4, initialCapacity);
        this.heap = new product[cap];
        this.size = 0;
        this.indexMap = new heap_index(cap * 2);
    }

    static int compareProducts(product a, product b) {
        int stockCmp = Integer.compare(a.getStock(), b.getStock());
        if (stockCmp != 0) {
            return stockCmp;
        }
        return a.getSku().compareTo(b.getSku());
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public void clear() {
        Arrays.fill(heap, 0, size, null);
        size = 0;
        indexMap.clear();
    }

    public product peek() { return size == 0 ? null : heap[0]; }

    public void insert(product product) {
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

    public product extractMin() {
        if (size == 0) {
            return null;
        }
        product min = heap[0];
        String minKey = normalizeKey(min.getSku());
        indexMap.remove(minKey);
        size--;
        if (size > 0) {
            product last = heap[size];
            heap[0] = last;
            heap[size] = null;
            indexMap.put(normalizeKey(last.getSku()), 0);
            siftDown(0);
        } else {
            heap[0] = null;
        }
        return min;
    }

    public boolean update(product product) {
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
        product last = heap[size];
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

    void siftUp(int idx) {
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

    void siftDown(int idx) {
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

    void swap(int i, int j) {
        product temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
        indexMap.put(normalizeKey(heap[i].getSku()), i);
        indexMap.put(normalizeKey(heap[j].getSku()), j);
    }

    void ensureCapacity(int minCapacity) {
        if (minCapacity <= heap.length) {
            return;
        }
        int newCap = Math.max(heap.length * 2, minCapacity);
        heap = Arrays.copyOf(heap, newCap);
    }

    static String normalizeKey(String sku) { return sku.trim().toUpperCase(); }

    public List<product> getTopK(int k) {
        int limit = Math.min(Math.max(0, k), size);
        List<product> result = new ArrayList<>(limit);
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
            product p = heap[i];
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
}
