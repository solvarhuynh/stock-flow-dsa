package stockflow.members.m2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;

// Cây AVL với khóa ghép (giá, SKU): chèn/xóa O(log n), tìm khoảng O(log n + k).
// Khóa ghép giúp nhiều sản phẩm trùng giá vẫn có vị trí riêng và thứ tự xác định.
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
        return priceCmp != 0 ? priceCmp : skuA.compareTo(skuB);
    }

    static int height(Node node) { return node == null ? 0 : node.height; }

    static void updateHeight(Node node) {
        node.height = 1 + Math.max(height(node.left), height(node.right));
    }

    static int balanceFactor(Node node) {
        return node == null ? 0 : height(node.left) - height(node.right);
    }

    // Xoay phải quanh y (dùng cho LL và LR), trả về gốc mới x.
    Node rotateRight(Node y) {
        Node x = y.left;
        Node middle = x.right;
        x.right = y;
        y.left = middle;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    // Xoay trái quanh x (dùng cho RR và RL), trả về gốc mới y.
    Node rotateLeft(Node x) {
        Node y = x.right;
        Node middle = y.left;
        y.left = x;
        x.right = middle;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    // 4 trường hợp mất cân bằng: LL, LR, RR, RL — mỗi phép xoay được đếm để báo cáo.
    Node rebalance(Node node) {
        updateHeight(node);
        int balance = balanceFactor(node);
        if (balance > 1) {
            if (balanceFactor(node.left) < 0) {
                lrRotations++;
                node.left = rotateLeft(node.left);
                return rotateRight(node);
            }
            llRotations++;
            return rotateRight(node);
        }
        if (balance < -1) {
            if (balanceFactor(node.right) > 0) {
                rlRotations++;
                node.right = rotateRight(node.right);
                return rotateLeft(node);
            }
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
            // Trùng đúng khóa (giá, SKU): cập nhật tham chiếu, không tạo nút trùng.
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

    // Xóa nút: 0 hoặc 1 con thì thay bằng con; 2 con thì thế bằng nút nhỏ nhất bên phải.
    Node deleteNode(Node node, long price, String sku) {
        if (node == null) {
            return null;
        }
        int cmp = compareKeys(price, sku, node.keyPrice, node.keySku);
        if (cmp < 0) {
            node.left = deleteNode(node.left, price, sku);
        } else if (cmp > 0) {
            node.right = deleteNode(node.right, price, sku);
        } else if (node.left == null || node.right == null) {
            size--;
            return node.left != null ? node.left : node.right;
        } else {
            Node successor = minNode(node.right);
            node.product = successor.product;
            node.keyPrice = successor.keyPrice;
            node.keySku = successor.keySku;
            node.right = deleteNode(node.right, successor.keyPrice, successor.keySku);
        }
        return rebalance(node);
    }

    Node minNode(Node node) {
        Node current = node;
        while (current.left != null) {
            current = current.left;
        }
        return current;
    }

    // Đổi giá = xóa khóa cũ rồi chèn khóa mới; không được sửa giá khi nút còn trong cây.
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
        int[] visited = {0};
        collectRange(root, minPrice, maxPrice, results, visited);
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        return new RangeSearchResult(results, visited[0], size, Math.round(elapsedMs * 10_000.0) / 10_000.0);
    }

    // Duyệt trái - gốc - phải và chỉ đi vào nhánh còn khả năng chứa giá trong khoảng.
    private void collectRange(Node node, long minPrice, long maxPrice, List<product> out, int[] visited) {
        if (node == null) {
            return;
        }
        visited[0]++;
        if (node.keyPrice >= minPrice) {
            collectRange(node.left, minPrice, maxPrice, out, visited);
        }
        if (node.keyPrice >= minPrice && node.keyPrice <= maxPrice) {
            out.add(node.product);
        }
        if (node.keyPrice <= maxPrice) {
            collectRange(node.right, minPrice, maxPrice, out, visited);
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

    // Kiểm tra thứ tự BST, chiều cao lưu đúng và |hệ số cân bằng| <= 1 (nằm ở check.java).
    public boolean isValidAvl() { return check.isValidAvl(this); }

    // Dữ liệu cho cây SVG ở DSA Lab; phần dựng hình nằm ở avl_view để file này chỉ còn thuật toán.
    public Map<String, Object> getSnapshot(int maxDepth, Long minPrice, Long maxPrice) {
        return new avl_view(this).getSnapshot(maxDepth, minPrice, maxPrice);
    }
}
