package stockflow.members.m4;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.Product;

/**
 * Low-stock & out-of-stock alert service built on top of StockMinHeap.
 * Clearly distinguishes:
 * 1. Top K lowest-stock items (from Min Heap regardless of each item's reorderLevel).
 * 2. Threshold alerts (products with stock == 0 or 0 < stock <= reorderLevel).
 *
 * Member: M4 - Phung Anh Khoi (25110244)
 */
public class AlertService {
    private final StockMinHeap minHeap;

    public AlertService(StockMinHeap minHeap) {
        this.minHeap = minHeap;
    }

    public List<Product> getTopLowestStock(int k) {
        int safeK = Math.max(1, Math.min(k, 200));
        return minHeap.getTopK(safeK);
    }

    public Map<String, Object> buildThresholdAlerts(List<Product> allProducts) {
        List<Product> outOfStock = new ArrayList<>();
        List<Product> lowStock = new ArrayList<>();

        for (Product p : allProducts) {
            if (p.getStock() <= 0) {
                outOfStock.add(p);
            } else if (p.getStock() <= p.getReorderLevel()) {
                lowStock.add(p);
            }
        }

        Comparator<Product> order = Comparator.comparingInt(Product::getStock).thenComparing(Product::getSku);
        outOfStock.sort(order);
        lowStock.sort(order);

        List<Map<String, Object>> outList = new ArrayList<>(outOfStock.size());
        for (Product p : outOfStock) {
            outList.add(p.toMap());
        }
        List<Map<String, Object>> lowList = new ArrayList<>(lowStock.size());
        for (Product p : lowStock) {
            lowList.add(p.toMap());
        }

        List<Map<String, Object>> combined = new ArrayList<>(outList.size() + lowList.size());
        combined.addAll(outList);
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
