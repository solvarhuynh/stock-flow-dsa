package stockflow.members.m2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.hash;
import stockflow.shared.product;

public class check {

    public static final class ConsistencyReport {
        public final boolean consistent;
        public final int hashTableSize;
        public final int avlSize;
        public final int heapSize;
        public final boolean avlValid;
        public final boolean heapValid;
        public final List<String> issues;

        public ConsistencyReport(
                int hashTableSize,
                int avlSize,
                int heapSize,
                boolean avlValid,
                boolean heapValid,
                List<String> issues) {
            this.hashTableSize = hashTableSize;
            this.avlSize = avlSize;
            this.heapSize = heapSize;
            this.avlValid = avlValid;
            this.heapValid = heapValid;
            this.issues = issues;
            this.consistent = issues.isEmpty();
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("consistent", consistent);
            map.put("hashTableSize", hashTableSize);
            map.put("avlSize", avlSize);
            map.put("heapSize", heapSize);
            map.put("avlValid", avlValid);
            map.put("heapValid", heapValid);
            map.put("issueCount", issues.size());
            map.put("issues", issues);
            return map;
        }
    }

    public List<String> validateProductInvariants(product p) {
        List<String> errors = new ArrayList<>();
        if (p == null) {
            errors.add("product reference is null.");
            return errors;
        }
        if (p.getSku() == null || p.getSku().trim().isEmpty()) {
            errors.add("product SKU is empty.");
        }
        if (p.getName() == null || p.getName().trim().isEmpty()) {
            errors.add("product name is empty for SKU=" + p.getSku());
        }
        if (p.getCategory() == null || p.getCategory().trim().isEmpty()) {
            errors.add("product category is empty for SKU=" + p.getSku());
        }
        if (p.getPrice() < 0) {
            errors.add("Negative price for SKU=" + p.getSku() + ": " + p.getPrice());
        }
        if (p.getStock() < 0) {
            errors.add("Negative stock for SKU=" + p.getSku() + ": " + p.getStock());
        }
        if (p.getReorderLevel() < 0) {
            errors.add("Negative reorderLevel for SKU=" + p.getSku() + ": " + p.getReorderLevel());
        }
        try {
            p.getInventoryValue();
        } catch (ArithmeticException ex) {
            errors.add("Inventory value overflow for SKU=" + p.getSku());
        }
        return errors;
    }

    public ConsistencyReport verifyAll(
            hash hashTable,
            List<product> avlInOrder,
            int avlSize,
            boolean avlValid,
            int heapSize,
            boolean heapValid,
            product heapMin) {
        List<String> issues = new ArrayList<>();
        int hashSize = hashTable.size();

        // 1. Cardinality agreement across all 3 active indices
        if (hashSize != avlSize) {
            issues.add("Size mismatch: HashTable=" + hashSize + " vs AVL=" + avlSize);
        }
        if (hashSize != heapSize) {
            issues.add("Size mismatch: HashTable=" + hashSize + " vs MinHeap=" + heapSize);
        }
        if (!avlValid) {
            issues.add("avl invariant check failed (balance factor or BST order violated).");
        }
        if (!heapValid) {
            issues.add("heap invariant check failed (heap order or heap_index violated).");
        }

        // 2. Verify every product in HashTable obeys product invariants and find true minimum stock
        product expectedMin = null;
        for (product p : hashTable.values()) {
            List<String> prodErrors = validateProductInvariants(p);
            if (!prodErrors.isEmpty()) {
                issues.addAll(prodErrors);
            }
            if (expectedMin == null
                    || p.getStock() < expectedMin.getStock()
                    || (p.getStock() == expectedMin.getStock()
                            && p.getSku().compareTo(expectedMin.getSku()) < 0)) {
                expectedMin = p;
            }
        }

        // 3. Verify every node in AVL points to an active product in HashTable with matching price (no stale nodes)
        long prevPrice = Long.MIN_VALUE;
        String prevSku = "";
        for (product avlProd : avlInOrder) {
            product primary = hashTable.get(avlProd.getSku());
            if (primary == null) {
                issues.add("Orphan AVL node for deleted SKU=" + avlProd.getSku());
                continue;
            }
            if (primary != avlProd) {
                issues.add("Split product instance between HashTable and AVL for SKU=" + avlProd.getSku());
            }
            if (primary.getPrice() != avlProd.getPrice()) {
                issues.add("Price mismatch between HashTable and AVL for SKU=" + avlProd.getSku());
            }
            // Verify ascending (price, sku) order from AVL in-order traversal
            if (avlProd.getPrice() < prevPrice
                    || (avlProd.getPrice() == prevPrice && avlProd.getSku().compareTo(prevSku) < 0)) {
                issues.add("AVL in-order sequence out of order at SKU=" + avlProd.getSku());
            }
            prevPrice = avlProd.getPrice();
            prevSku = avlProd.getSku();
        }

        // 4. Verify MinHeap root matches true minimum stock across HashTable
        if (expectedMin == null && heapMin != null) {
            issues.add("Heap root is non-null while HashTable is empty.");
        } else if (expectedMin != null && heapMin == null) {
            issues.add("Heap root is null while HashTable has " + hashSize + " products.");
        } else if (expectedMin != null && heapMin != null) {
            if (!expectedMin.getSku().equals(heapMin.getSku())
                    || expectedMin.getStock() != heapMin.getStock()) {
                issues.add("Heap root mismatch: expected " + expectedMin.getSku()
                        + "(stock=" + expectedMin.getStock() + ") but got "
                        + heapMin.getSku() + "(stock=" + heapMin.getStock() + ")");
            }
        }

        return new ConsistencyReport(hashSize, avlSize, heapSize, avlValid, heapValid, issues);
    }

    // Kiểm tra cây AVL: đúng thứ tự (giá, SKU), chiều cao lưu đúng và |cân bằng| <= 1.
    static boolean isValidAvl(avl tree) { return checkAvl(tree.root, null, null); }

    private static boolean checkAvl(avl.Node node, avl.Node minBound, avl.Node maxBound) {
        if (node == null) {
            return true;
        }
        if (minBound != null && avl.compareKeys(node.keyPrice, node.keySku, minBound.keyPrice, minBound.keySku) <= 0) {
            return false;
        }
        if (maxBound != null && avl.compareKeys(node.keyPrice, node.keySku, maxBound.keyPrice, maxBound.keySku) >= 0) {
            return false;
        }
        if (node.height != 1 + Math.max(avl.height(node.left), avl.height(node.right))) {
            return false;
        }
        if (Math.abs(avl.balanceFactor(node)) > 1) {
            return false;
        }
        return checkAvl(node.left, minBound, node) && checkAvl(node.right, node, maxBound);
    }
}
