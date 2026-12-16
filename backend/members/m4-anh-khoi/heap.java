package stockflow.members.m4;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

// Min Heap trên mảng theo khóa (tồn kho, SKU): peek O(1), insert/update/remove O(log n).
// heap_index (bảng băm phụ) lưu SKU -> vị trí để không phải duyệt mảng khi cập nhật hoặc xóa.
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

    // So sánh khóa ghép: tồn kho trước, cùng tồn kho thì so SKU để thứ tự xác định.
    static int compareProducts(product a, product b) {
        int stockCmp = Integer.compare(a.getStock(), b.getStock());
        return stockCmp != 0 ? stockCmp : a.getSku().compareTo(b.getSku());
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public void clear() {
        Arrays.fill(heap, 0, size, null);
        size = 0;
        indexMap.clear();
    }

    public product peek() { return size == 0 ? null : heap[0]; }

    // Đã có SKU trong Heap thì cập nhật tại chỗ (siftUp + siftDown), ngược lại chèn cuối rồi vun lên.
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

    // Lấy gốc, đưa phần tử cuối lên gốc rồi vun xuống.
    public product extractMin() {
        if (size == 0) {
            return null;
        }
        product min = heap[0];
        indexMap.remove(normalizeKey(min.getSku()));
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

    // Vun lên: đổi chỗ với cha khi nhỏ hơn cha.
    void siftUp(int idx) {
        while (idx > 0) {
            int parent = (idx - 1) / 2;
            if (compareProducts(heap[idx], heap[parent]) >= 0) {
                return;
            }
            swap(idx, parent);
            idx = parent;
        }
    }

    // Vun xuống: đổi chỗ với con nhỏ hơn trong hai con.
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
                return;
            }
            swap(idx, smallest);
            idx = smallest;
        }
    }

    // Đổi chỗ đồng thời cập nhật vị trí mới trong bảng chỉ số.
    void swap(int i, int j) {
        product temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
        indexMap.put(normalizeKey(heap[i].getSku()), i);
        indexMap.put(normalizeKey(heap[j].getSku()), j);
    }

    void ensureCapacity(int minCapacity) {
        if (minCapacity > heap.length) {
            heap = Arrays.copyOf(heap, Math.max(heap.length * 2, minCapacity));
        }
    }

    static String normalizeKey(String sku) { return sku.trim().toUpperCase(); }

    // Kiểm tra cả hai bất biến: cha <= con và bảng chỉ số trỏ đúng vị trí.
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

    // Dữ liệu cho cây Heap SVG ở DSA Lab (duyệt mảng theo chỉ số 0..maxNodes-1).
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
