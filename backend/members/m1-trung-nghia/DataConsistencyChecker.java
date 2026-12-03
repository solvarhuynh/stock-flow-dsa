package stockflow.members.m1;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.Product;

/**
 * Product data rules and cross-structure consistency verification (M1-03).
 *
 * M1 defines product invariants and verifies that ProductHashTable (M1),
 * PriceAVLTree (M2), and StockMinHeap (M4) remain synchronized on a single
 * source of truth without duplicating M2/M3/M4 algorithms.
 *
 * Member: M1 - Huynh Trung Nghia (24133903)
 */
public class DataConsistencyChecker {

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

    /**
     * Checks domain invariants of a single Product instance.
     */
    public List<String> validateProductInvariants(Product p) {
        List<String> errors = new ArrayList<>();
        if (p == null) {
            errors.add("Product reference is null.");
            return errors;
        }
        if (p.getSku() == null || p.getSku().trim().isEmpty()) {
            errors.add("Product SKU is empty.");
        }
        if (p.getName() == null || p.getName().trim().isEmpty()) {
            errors.add("Product name is empty for SKU=" + p.getSku());
        }
        if (p.getCategory() == null || p.getCategory().trim().isEmpty()) {
            errors.add("Product category is empty for SKU=" + p.getSku());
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

    /**
     * Verifies consistency across HashTable (M1), PriceAVLTree (M2), and StockMinHeap (M4).
     * Takes read-only views from M4's InventoryService coordinator so M1 stays decoupled from
     * M2/M4 internal implementation details.
     */
    public ConsistencyReport verifyAll(
            ProductHashTable hashTable,
            List<Product> avlInOrder,
            int avlSize,
            boolean avlValid,
            int heapSize,
            boolean heapValid,
            Product heapMin) {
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
            issues.add("PriceAVLTree invariant check failed (balance factor or BST order violated).");
        }
        if (!heapValid) {
            issues.add("StockMinHeap invariant check failed (heap order or SkuIndexMap violated).");
        }

        // 2. Verify every product in HashTable obeys product invariants and find true minimum stock
        Product expectedMin = null;
        for (Product p : hashTable.values()) {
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
        for (Product avlProd : avlInOrder) {
            Product primary = hashTable.get(avlProd.getSku());
            if (primary == null) {
                issues.add("Orphan AVL node for deleted SKU=" + avlProd.getSku());
                continue;
            }
            if (primary != avlProd) {
                issues.add("Split Product instance between HashTable and AVL for SKU=" + avlProd.getSku());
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
}
