package stockflow.members.m2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

// AVL theo khóa (giá, SKU): chèn, xóa và 4 trường hợp cân bằng.
public class avl {
    public static final class Node {
        product product;
        long keyPrice;
        String keySku;
        Node left;
        Node right;
        int height;

        Node(product product) {
            this.product = product;
            this.keyPrice = product.getPrice();
            this.keySku = product.getSku();
            this.height = 1;
        }
    }

    Node root;
    int size;
    int llRotations;
    int rrRotations;
    int lrRotations;
    int rlRotations;

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public int getHeight() { return height(root); }
    public int getLlRotations() { return llRotations; }
    public int getRrRotations() { return rrRotations; }
    public int getLrRotations() { return lrRotations; }
    public int getRlRotations() { return rlRotations; }

    public void clear() {
        root = null;
        size = 0;
        llRotations = 0;
        rrRotations = 0;
        lrRotations = 0;
        rlRotations = 0;
    }

    static int compareKeys(long priceA, String skuA, long priceB, String skuB) {
        int priceCmp = Long.compare(priceA, priceB);
        if (priceCmp != 0) {
            return priceCmp;
        }
        return skuA.compareTo(skuB);
    }

    static int height(Node node) { return node == null ? 0 : node.height; }

    static void updateHeight(Node node) {
        node.height = 1 + Math.max(height(node.left), height(node.right));
    }

    static int balanceFactor(Node node) { return node == null ? 0 : height(node.left) - height(node.right); }

    Node rotateRight(Node y) {
        Node x = y.left;
        Node t2 = x.right;
        x.right = y;
        y.left = t2;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    Node rotateLeft(Node x) {
        Node y = x.right;
        Node t2 = y.left;
        y.left = x;
        x.right = t2;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    Node rebalance(Node node) {
        updateHeight(node);
        int balance = balanceFactor(node);

        // Left-heavy
        if (balance > 1) {
            if (balanceFactor(node.left) < 0) {
                // Left-Right (LR) case
                lrRotations++;
                node.left = rotateLeft(node.left);
                return rotateRight(node);
            }
            // Left-Left (LL) case
            llRotations++;
            return rotateRight(node);
        }

        // Right-heavy
        if (balance < -1) {
            if (balanceFactor(node.right) > 0) {
                // Right-Left (RL) case
                rlRotations++;
                node.right = rotateRight(node.right);
                return rotateLeft(node);
            }
            // Right-Right (RR) case
            rrRotations++;
            return rotateLeft(node);
        }

        return node;
    }

    public void insert(product product) {
        if (product == null) {
            throw new IllegalArgumentException("Sản phẩm không được null.");
        }
        root = insertNode(root, product);
    }

    Node insertNode(Node node, product product) {
        if (node == null) {
            size++;
            return new Node(product);
        }
        int cmp = compareKeys(product.getPrice(), product.getSku(), node.keyPrice, node.keySku);
        if (cmp < 0) {
            node.left = insertNode(node.left, product);
        } else if (cmp > 0) {
            node.right = insertNode(node.right, product);
        } else {
            // Same composite key (price, sku): update reference without duplicating
            node.product = product;
            return node;
        }
        return rebalance(node);
    }

    public boolean delete(long price, String sku) {
        int before = size;
        root = deleteNode(root, price, sku);
        return size < before;
    }

    Node deleteNode(Node node, long price, String sku) {
        if (node == null) {
            return null;
        }
        int cmp = compareKeys(price, sku, node.keyPrice, node.keySku);
        if (cmp < 0) {
            node.left = deleteNode(node.left, price, sku);
        } else if (cmp > 0) {
            node.right = deleteNode(node.right, price, sku);
        } else {
            if (node.left == null || node.right == null) {
                size--;
                return (node.left != null) ? node.left : node.right;
            }
            Node successor = minNode(node.right);
            node.product = successor.product;
            node.keyPrice = successor.keyPrice;
            node.keySku = successor.keySku;
            node.right = deleteNode(node.right, successor.keyPrice, successor.keySku);
        }
        return rebalance(node);
    }

    Node minNode(Node node) {
        Node curr = node;
        while (curr.left != null) {
            curr = curr.left;
        }
        return curr;
    }

    public void updatePrice(product product, long oldPrice, long newPrice) {
        delete(oldPrice, product.getSku());
        product.setPrice(newPrice);
        insert(product);
    }


    public static final class RangeSearchResult {
        public final List<product> products;
        public final int visitedNodes;
        public final int totalNodes;
        public final double elapsedMs;

        public RangeSearchResult(List<product> products, int visitedNodes, int totalNodes, double elapsedMs) {
            this.products = products;
            this.visitedNodes = visitedNodes;
            this.totalNodes = totalNodes;
            this.elapsedMs = elapsedMs;
        }
    }

    public RangeSearchResult rangeSearch(long minPrice, long maxPrice) {
        if (minPrice > maxPrice) {
            throw new IllegalArgumentException("Giá tối thiểu không được lớn hơn giá tối đa.");
        }
        long startNs = System.nanoTime();
        List<product> results = new ArrayList<>();
        int[] visited = new int[] {0};
        rangeSearchRecursive(root, minPrice, maxPrice, results, visited);
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        return new RangeSearchResult(
                results,
                visited[0],
                size,
                Math.round(elapsedMs * 10000.0) / 10000.0);
    }

    private void rangeSearchRecursive(
            Node node, long minPrice, long maxPrice, List<product> out, int[] visited) {
        if (node == null) {
            return;
        }
        visited[0]++;
        // Only explore left subtree if there could be prices >= minPrice
        if (node.keyPrice >= minPrice) {
            rangeSearchRecursive(node.left, minPrice, maxPrice, out, visited);
        }
        if (node.keyPrice >= minPrice && node.keyPrice <= maxPrice) {
            out.add(node.product);
        }
        // Only explore right subtree if there could be prices <= maxPrice
        if (node.keyPrice <= maxPrice) {
            rangeSearchRecursive(node.right, minPrice, maxPrice, out, visited);
        }
    }

    public List<product> inOrder() {
        List<product> list = new ArrayList<>(size);
        inOrderRecursive(root, list);
        return list;
    }

    private void inOrderRecursive(Node node, List<product> out) {
        if (node == null) {
            return;
        }
        inOrderRecursive(node.left, out);
        out.add(node.product);
        inOrderRecursive(node.right, out);
    }

    public boolean isValidAvl() { return checkAvl(root, null, null); }

    private boolean checkAvl(Node node, Node minBound, Node maxBound) {
        if (node == null) {
            return true;
        }
        if (minBound != null && compareKeys(node.keyPrice, node.keySku, minBound.keyPrice, minBound.keySku) <= 0) {
            return false;
        }
        if (maxBound != null && compareKeys(node.keyPrice, node.keySku, maxBound.keyPrice, maxBound.keySku) >= 0) {
            return false;
        }
        int expectedHeight = 1 + Math.max(height(node.left), height(node.right));
        if (node.height != expectedHeight) {
            return false;
        }
        if (Math.abs(balanceFactor(node)) > 1) {
            return false;
        }
        return checkAvl(node.left, minBound, node) && checkAvl(node.right, node, maxBound);
    }

    public Map<String, Object> getSnapshot(int maxDepth, Long minPrice, Long maxPrice) {
        int safeDepth = Math.max(1, Math.min(maxDepth, 5));
        List<Map<String, Object>> nodes = new ArrayList<>();
        collectSnapshot(root, null, "root", 0, 0, safeDepth, minPrice, maxPrice, nodes);
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("size", size);
        snapshot.put("height", getHeight());
        snapshot.put("isBalanced", isValidAvl());
        snapshot.put("rotations", Map.of(
                "LL", llRotations,
                "RR", rrRotations,
                "LR", lrRotations,
                "RL", rlRotations));
        snapshot.put("maxDepthShown", safeDepth);
        snapshot.put("nodes", nodes);
        return snapshot;
    }

    private void collectSnapshot(
            Node node,
            String parentId,
            String side,
            int depth,
            int positionInLevel,
            int maxDepth,
            Long minPrice,
            Long maxPrice,
            List<Map<String, Object>> out) {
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
        entry.put("balanceFactor", balanceFactor(node));
        entry.put("inRange", inRange);
        out.add(entry);
        collectSnapshot(node.left, id, "left", depth + 1, positionInLevel * 2, maxDepth, minPrice, maxPrice, out);
        collectSnapshot(node.right, id, "right", depth + 1, positionInLevel * 2 + 1, maxDepth, minPrice, maxPrice, out);
    }
}
