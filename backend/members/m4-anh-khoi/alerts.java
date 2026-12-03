package stockflow.members.m4;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

public class alerts {
    private final heap minHeap;

    public alerts(heap minHeap) {
        this.minHeap = minHeap;
    }

    public List<product> getTopLowestStock(int k) {
        int safeK = Math.max(1, Math.min(k, 200));
        return minHeap.getTopK(safeK);
    }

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
