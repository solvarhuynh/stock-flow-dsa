package stockflow.members.m2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.JsonUtils;
import stockflow.shared.Product;

/**
 * Standalone and API demo for M2 - Huynh Thanh Huy (PriceAVLTree & Range Search).
 */
public class M2Demo {
    public static Map<String, Object> runDemo(Map<String, Object> input) {
        long minPrice = JsonUtils.optionalLong(input, "minPrice", 200_000L);
        long maxPrice = JsonUtils.optionalLong(input, "maxPrice", 900_000L);

        PriceAVLTree avl = new PriceAVLTree();
        String ts = "2026-03-01T08:00:00";
        List<Product> sample = List.of(
                new Product("AVL-01", "Chuột quang cơ bản", "Electronics", 150_000L, 40, 10, ts, ts),
                new Product("AVL-02", "Đèn bàn học LED", "Home", 320_000L, 25, 10, ts, ts),
                new Product("AVL-03", "Bình giữ nhiệt 750ml", "Home", 320_000L, 18, 10, ts, ts), // same price tie-break
                new Product("AVL-04", "Tai nghe chụp tai", "Electronics", 580_000L, 30, 10, ts, ts),
                new Product("AVL-05", "Bàn phím cơ 75%", "Electronics", 890_000L, 12, 5, ts, ts),
                new Product("AVL-06", "Màn hình 24 inch IPS", "Electronics", 2_650_000L, 8, 3, ts, ts),
                new Product("AVL-07", "Sạc dự phòng 20000mAh", "Electronics", 490_000L, 50, 15, ts, ts),
                new Product("AVL-08", "Thảm tập Yoga TPE", "Sports", 260_000L, 35, 10, ts, ts)
        );
        for (Product p : sample) {
            avl.insert(p);
        }

        PriceAVLTree.RangeSearchResult found = avl.rangeSearch(minPrice, maxPrice);
        List<Map<String, Object>> matched = new ArrayList<>();
        for (Product p : found.products) {
            matched.add(p.toMap());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M2 - Huỳnh Thanh Huy (25110210)");
        result.put("structure", "PriceAVLTree (Composite key: price, SKU)");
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
        result.put("snapshot", avl.getSnapshot(4, minPrice, maxPrice));
        return result;
    }

    public static void main(String[] args) {
        Map<String, Object> input = new LinkedHashMap<>();
        if (args.length >= 2) {
            input.put("minPrice", Long.parseLong(args[0]));
            input.put("maxPrice", Long.parseLong(args[1]));
        }
        System.out.println(JsonUtils.stringify(runDemo(input)));
    }
}
