package stockflow.members.m2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.hash;
import stockflow.members.m4.heap;
import stockflow.shared.json;
import stockflow.shared.product;

public class demo {
    public static Map<String, Object> runDemo(Map<String, Object> input) {
        long minPrice = json.optionalLong(input, "minPrice", 200_000L);
        long maxPrice = json.optionalLong(input, "maxPrice", 900_000L);
        avl avl = new avl();
        hash table = new hash();
        heap stockHeap = new heap();
        String ts = "2026-03-01T08:00:00";
        List<product> sample = List.of(
                new product("AVL-01", "Chuột quang cơ bản", "Điện tử", 150_000L, 40, 10, ts, ts),
                new product("AVL-02", "Đèn bàn học LED", "Gia dụng", 320_000L, 25, 10, ts, ts),
                new product("AVL-03", "Bình giữ nhiệt 750ml", "Gia dụng", 320_000L, 18, 10, ts, ts), // same price tie-break
                new product("AVL-04", "Tai nghe chụp tai", "Điện tử", 580_000L, 30, 10, ts, ts),
                new product("AVL-05", "Bàn phím cơ 75%", "Điện tử", 890_000L, 12, 5, ts, ts),
                new product("AVL-06", "Màn hình 24 inch IPS", "Điện tử", 2_650_000L, 8, 3, ts, ts),
                new product("AVL-07", "Sạc dự phòng 20000mAh", "Điện tử", 490_000L, 50, 15, ts, ts),
                new product("AVL-08", "Thảm tập Yoga TPE", "Thể thao", 260_000L, 35, 10, ts, ts)
        );
        for (product p : sample) {
            avl.insert(p);
            table.put(p);
            stockHeap.insert(p);
        }

        avl.RangeSearchResult found = avl.rangeSearch(minPrice, maxPrice);
        List<Map<String, Object>> matched = new ArrayList<>();
        for (product p : found.products) {
            matched.add(p.toMap());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M2 - Huỳnh Thanh Huy (25110210)");
        result.put("structure", "avl (Composite key: price, SKU)");
        result.put("totalNodes", avl.size());
        result.put("treeHeight", avl.getHeight());
        result.put("isBalanced", avl.isValidAvl());
        result.put("rotations", Map.of(
                "LL", avl.getLlRotations(),
                "RR", avl.getRrRotations(),
                "LR", avl.getLrRotations(),
                "RL", avl.getRlRotations()));
        result.put("queryRange", Map.of("minPrice", minPrice, "maxPrice", maxPrice));
        result.put("visitedNodes", found.visitedNodes);
        result.put("matchedCount", matched.size());
        result.put("matchedProducts", matched);
        result.put("consistency", new check().verifyAll(table, avl.inOrder(), avl.size(),
                avl.isValidAvl(), stockHeap.size(), stockHeap.isValidMinHeap(), stockHeap.peek()).toMap());
        result.put("snapshot", avl.getSnapshot(4, minPrice, maxPrice));
        return result;
    }

    public static void main(String[] args) {
        Map<String, Object> input = new LinkedHashMap<>();
        if (args.length >= 2) {
            input.put("minPrice", Long.parseLong(args[0]));
            input.put("maxPrice", Long.parseLong(args[1]));
        }
        stockflow.app.console.print("m2", runDemo(input));
    }
}
