package stockflow.members.m4;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

// Hai câu hỏi khác nhau: Top K tồn thấp nhất (theo Heap) và cảnh báo theo ngưỡng từng sản phẩm.
public class alerts {
    private final heap minHeap;

    public alerts(heap minHeap) {
        this.minHeap = minHeap;
    }

    // Top K không phá Heap chính: dùng Min Heap phụ chứa chỉ số ứng viên.
    // Mỗi bước lấy ứng viên nhỏ nhất rồi thêm hai con của nó; tối đa 2k + 1 phần tử, O(k log k).
    public List<product> getTopLowestStock(int k) {
        int limit = Math.min(Math.max(0, k), 200);
        limit = Math.min(limit, minHeap.size);
        List<product> result = new ArrayList<>(limit);
        if (limit == 0) {
            return result;
        }
        int[] aux = new int[limit * 2 + 2];
        int auxSize = 0;
        aux[auxSize++] = 0;
        while (auxSize > 0 && result.size() < limit) {
            int best = aux[0];
            auxSize--;
            if (auxSize > 0) {
                aux[0] = aux[auxSize];
                siftDown(aux, auxSize, 0);
            }
            result.add(minHeap.heap[best]);
            int left = best * 2 + 1;
            int right = best * 2 + 2;
            if (left < minHeap.size) {
                aux[auxSize] = left;
                siftUp(aux, auxSize++);
            }
            if (right < minHeap.size) {
                aux[auxSize] = right;
                siftUp(aux, auxSize++);
            }
        }
        return result;
    }

    private void siftUp(int[] aux, int idx) {
        while (idx > 0) {
            int parent = (idx - 1) / 2;
            if (heap.compareProducts(minHeap.heap[aux[idx]], minHeap.heap[aux[parent]]) >= 0) {
                return;
            }
            int tmp = aux[idx];
            aux[idx] = aux[parent];
            aux[parent] = tmp;
            idx = parent;
        }
    }

    private void siftDown(int[] aux, int auxSize, int idx) {
        while (true) {
            int left = idx * 2 + 1;
            int right = idx * 2 + 2;
            int smallest = idx;
            if (left < auxSize
                    && heap.compareProducts(minHeap.heap[aux[left]], minHeap.heap[aux[smallest]]) < 0) {
                smallest = left;
            }
            if (right < auxSize
                    && heap.compareProducts(minHeap.heap[aux[right]], minHeap.heap[aux[smallest]]) < 0) {
                smallest = right;
            }
            if (smallest == idx) {
                return;
            }
            int tmp = aux[idx];
            aux[idx] = aux[smallest];
            aux[smallest] = tmp;
            idx = smallest;
        }
    }

    // Cảnh báo theo ngưỡng: hết hàng khi stock = 0, sắp hết khi stock <= reorderLevel.
    public Map<String, Object> buildThresholdAlerts(List<product> allProducts) {
        List<product> outOfStock = new ArrayList<>();
        List<product> lowStock = new ArrayList<>();
        for (product p : allProducts) {
            if (p.getStock() <= 0) {
                outOfStock.add(p);
            } else if (p.getStock() <= p.getReorderLevel()) {
                lowStock.add(p);
            }
        }
        Comparator<product> order = Comparator.comparingInt(product::getStock).thenComparing(product::getSku);
        outOfStock.sort(order);
        lowStock.sort(order);
        List<Map<String, Object>> outList = new ArrayList<>(outOfStock.size());
        for (product p : outOfStock) {
            outList.add(p.toMap());
        }
        List<Map<String, Object>> lowList = new ArrayList<>(lowStock.size());
        for (product p : lowStock) {
            lowList.add(p.toMap());
        }
        List<Map<String, Object>> combined = new ArrayList<>(outList);
        combined.addAll(lowList);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("outOfStockCount", outOfStock.size());
        result.put("lowStockCount", lowStock.size());
        result.put("totalAlertCount", combined.size());
        result.put("outOfStock", outList);
        result.put("lowStock", lowList);
        result.put("alerts", combined);
        return result;
    }
}
