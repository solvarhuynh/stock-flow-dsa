package stockflow.members.m4;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.json;
import stockflow.shared.product;

public class demo {
    public static Map<String, Object> runDemo(Map<String, Object> input) {
        int topK = json.optionalInt(input, "k", 5);
        String ts = "2026-03-10T09:00:00";

        List<product> products = List.of(
                new product("HP-01", "Cáp sạc USB-C", "Điện tử", 120_000L, 45, 15, ts, ts),
                new product("HP-02", "Chuột không dây", "Điện tử", 390_000L, 0, 10, ts, ts),
                new product("HP-03", "Đèn bàn LED", "Gia dụng", 310_000L, 4, 15, ts, ts),
                new product("HP-04", "Bàn phím cơ", "Điện tử", 1_150_000L, 4, 3, ts, ts), // low raw stock, above reorderLevel=3
                new product("HP-05", "Thảm Yoga", "Thể thao", 250_000L, 12, 20, ts, ts),
                new product("HP-06", "Bình giữ nhiệt", "Gia dụng", 210_000L, 90, 20, ts, ts),
                new product("HP-07", "Tai nghe Bluetooth", "Điện tử", 680_000L, 2, 10, ts, ts)
        );
        heap heap = new heap();
        for (product p : products) {
            heap.insert(p);
        }
        alerts alertService = new alerts(heap);
        List<product> lowest = alertService.getTopLowestStock(topK);
        List<Map<String, Object>> lowestMaps = new ArrayList<>();
        for (product p : lowest) {
            lowestMaps.add(p.toMap());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M4 - Phùng Anh Khôi (25110244)");
        result.put("structure", "heap (Binary Min Heap + heap_index)");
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
        stockflow.app.console.print("m4", runDemo(Map.of()));
    }
}
