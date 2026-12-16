package stockflow.members.m2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Lớp chỉ đọc: dựng dữ liệu cây AVL cho hình SVG ở DSA Lab.
// Không sửa cây; chỉ duyệt Node và ghi lại vị trí để frontend vẽ cạnh trái/phải.
public class avl_view {
    private final avl tree;

    avl_view(avl tree) { this.tree = tree; }

    // maxDepth giới hạn 1..5 tầng để cây còn dễ nhìn.
    public Map<String, Object> getSnapshot(int maxDepth, Long minPrice, Long maxPrice) {
        int safeDepth = Math.max(1, Math.min(maxDepth, 5));
        List<Map<String, Object>> nodes = new ArrayList<>();
        collect(tree.root, null, "root", 0, 0, safeDepth, minPrice, maxPrice, nodes);
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("size", tree.size());
        snapshot.put("height", tree.getHeight());
        snapshot.put("isBalanced", tree.isValidAvl());
        snapshot.put("rotations", Map.of(
                "LL", tree.getLlRotations(),
                "RR", tree.getRrRotations(),
                "LR", tree.getLrRotations(),
                "RL", tree.getRlRotations()));
        snapshot.put("maxDepthShown", safeDepth);
        snapshot.put("nodes", nodes);
        return snapshot;
    }

    // positionInLevel: 0,1 ở tầng 1; 0..3 ở tầng 2... đủ để tính tọa độ ngang.
    private void collect(avl.Node node, String parentId, String side, int depth, int positionInLevel,
                         int maxDepth, Long minPrice, Long maxPrice, List<Map<String, Object>> out) {
        if (node == null || depth >= maxDepth) {
            return;
        }
        String id = depth + "-" + positionInLevel;
        boolean inRange = minPrice != null && maxPrice != null
                && node.keyPrice >= minPrice && node.keyPrice <= maxPrice;
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", id);
        entry.put("parentId", parentId);
        entry.put("side", side);
        entry.put("depth", depth);
        entry.put("position", positionInLevel);
        entry.put("sku", node.keySku);
        entry.put("name", node.product.getName());
        entry.put("price", node.keyPrice);
        entry.put("height", node.height);
        entry.put("balanceFactor", avl.balanceFactor(node));
        entry.put("inRange", inRange);
        out.add(entry);
        collect(node.left, id, "left", depth + 1, positionInLevel * 2, maxDepth, minPrice, maxPrice, out);
        collect(node.right, id, "right", depth + 1, positionInLevel * 2 + 1, maxDepth, minPrice, maxPrice, out);
    }
}
