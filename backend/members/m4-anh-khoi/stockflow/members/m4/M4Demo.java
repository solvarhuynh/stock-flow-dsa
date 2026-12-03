package stockflow.members.m4;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.JsonUtils;
import stockflow.shared.Product;

/**
 * Standalone and API demo for M4 - Phung Anh Khoi (StockMinHeap & AlertService).
 */
public class M4Demo {
    public static Map<String, Object> runDemo(Map<String, Object> input) {
        int topK = JsonUtils.optionalInt(input, "k", 5);
        String ts = "2026-03-10T09:00:00";

        List<Product> products = List.of(
                new Product("HP-01", "Cáp sạc USB-C", "Electronics", 120_000L, 45, 15, ts, ts),
                new Product("HP-02", "Chuột không dây", "Electronics", 390_000L, 0, 10, ts, ts),
                new Product("HP-03", "Đèn bàn LED", "Home", 310_000L, 4, 15, ts, ts),
                new Product("HP-04", "Bàn phím cơ", "Electronics", 1_150_000L, 4, 3, ts, ts), // low raw stock, above reorderLevel=3
                new Product("HP-05", "Thảm Yoga", "Sports", 250_000L, 12, 20, ts, ts),
                new Product("HP-06", "Bình giữ nhiệt", "Home", 210_000L, 90, 20, ts, ts),
                new Product("HP-07", "Tai nghe Bluetooth", "Electronics", 680_000L, 2, 10, ts, ts)
        );

        StockMinHeap heap = new StockMinHeap();
        for (Product p : products) {
            heap.insert(p);
        }
        AlertService alertService = new AlertService(heap);
        List<Product> lowest = alertService.getTopLowestStock(topK);
        List<Map<String, Object>> lowestMaps = new ArrayList<>();
        for (Product p : lowest) {
            lowestMaps.add(p.toMap());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M4 - Phùng Anh Khôi (25110244)");
        result.put("structure", "StockMinHeap (Binary Min Heap + SkuIndexMap)");
        result.put("heapSizeBeforeTopK", heap.size());
        result.put("heapValid", heap.isValidMinHeap());
        result.put("topKRequested", topK);
        result.put("topLowestStock", lowestMaps);
        result.put("heapSizeAfterTopK", heap.size()); // proves non-destructive Top K
        result.put("thresholdAlerts", alertService.buildThresholdAlerts(products));
        result.put("snapshot", heap.getSnapshot(15));
        return result;
    }

    public static void main(String[] args) {
        System.out.println(JsonUtils.stringify(runDemo(Map.of())));
    }
}
