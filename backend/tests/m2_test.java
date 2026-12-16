package stockflow.tests;

import java.util.List;
import stockflow.members.m2.avl;
import stockflow.members.m2.check;
import stockflow.shared.data;
import stockflow.shared.product;

public class m2_test {
    private static final String TS = "2026-01-01T00:00:00";

    public static int runAll() {
        int passed = 0;
        testLlRotation(); passed++;
        testRrRotation(); passed++;
        testLrRotation(); passed++;
        testRlRotation(); passed++;
        testDuplicatePricesAndDelete(); passed++;
        testRangeSearchAndEmptyRange(); passed++;
        testUpdatePriceRemovesOldKey(); passed++;
        testLargeBalancedDataset(); passed++;
        testProductInvariantChecker(); passed++;
        return passed;
    }

    private static product prod(String sku, long price) { return new product(sku, "Name " + sku, "Cat", price, 10, 2, TS, TS); }

    private static void testLlRotation() {
        avl tree = new avl();
        tree.insert(prod("P3", 300_000));
        tree.insert(prod("P2", 200_000));
        tree.insert(prod("P1", 100_000));
        assertTrue(tree.getLlRotations() >= 1, "LL rotation triggered");
        assertTrue(tree.isValidAvl(), "tree balanced after LL");
        assertEquals(2, tree.getHeight(), "height is 2");
    }

    private static void testRrRotation() {
        avl tree = new avl();
        tree.insert(prod("P1", 100_000));
        tree.insert(prod("P2", 200_000));
        tree.insert(prod("P3", 300_000));
        assertTrue(tree.getRrRotations() >= 1, "RR rotation triggered");
        assertTrue(tree.isValidAvl(), "tree balanced after RR");
        assertEquals(2, tree.getHeight(), "height is 2");
    }

    private static void testLrRotation() {
        avl tree = new avl();
        tree.insert(prod("P3", 300_000));
        tree.insert(prod("P1", 100_000));
        tree.insert(prod("P2", 200_000));
        assertTrue(tree.getLrRotations() >= 1, "LR rotation triggered");
        assertTrue(tree.isValidAvl(), "tree balanced after LR");
        assertEquals(2, tree.getHeight(), "height is 2");
    }

    private static void testRlRotation() {
        avl tree = new avl();
        tree.insert(prod("P1", 100_000));
        tree.insert(prod("P3", 300_000));
        tree.insert(prod("P2", 200_000));
        assertTrue(tree.getRlRotations() >= 1, "RL rotation triggered");
        assertTrue(tree.isValidAvl(), "tree balanced after RL");
        assertEquals(2, tree.getHeight(), "height is 2");
    }

    private static void testDuplicatePricesAndDelete() {
        avl tree = new avl();
        tree.insert(prod("SKU-B", 500_000));
        tree.insert(prod("SKU-A", 500_000));
        tree.insert(prod("SKU-C", 500_000));
        tree.insert(prod("SKU-D", 250_000));
        assertEquals(4, tree.size(), "all duplicate-price products inserted");
        List<product> ordered = tree.inOrder();
        assertEquals("SKU-D", ordered.get(0).getSku(), "lowest price first");
        assertEquals("SKU-A", ordered.get(1).getSku(), "tie-break SKU-A");
        assertEquals("SKU-B", ordered.get(2).getSku(), "tie-break SKU-B");
        assertEquals("SKU-C", ordered.get(3).getSku(), "tie-break SKU-C");
        assertTrue(tree.delete(500_000, "SKU-B"), "delete specific duplicate price SKU");
        assertEquals(3, tree.size(), "size after delete");
        assertTrue(tree.isValidAvl(), "valid AVL after delete");
    }

    private static void testRangeSearchAndEmptyRange() {
        avl tree = new avl();
        for (int i = 1; i <= 100; i++) {
            tree.insert(prod(String.format("P-%03d", i), i * 10_000L));
        }
        avl.RangeSearchResult res = tree.rangeSearch(250_000L, 350_000L);
        assertEquals(11, res.products.size(), "11 products in [250k, 350k]");
        assertTrue(res.visitedNodes < 100, "BST pruning skips unrelated branches");
        for (int i = 1; i < res.products.size(); i++) {
            assertTrue(res.products.get(i - 1).getPrice() <= res.products.get(i).getPrice(), "ascending order");
        }

        avl.RangeSearchResult empty = tree.rangeSearch(5_000_000L, 6_000_000L);
        assertEquals(0, empty.products.size(), "empty range returns 0");
        assertTrue(empty.visitedNodes <= 10, "empty range prunes almost entire tree");
    }

    private static void testUpdatePriceRemovesOldKey() {
        avl tree = new avl();
        product p = prod("UPD-1", 100_000L);
        tree.insert(p);
        tree.insert(prod("UPD-2", 500_000L));
        tree.updatePrice(p, 100_000L, 900_000L);
        assertEquals(2, tree.size(), "size unchanged after price update");
        assertEquals(0, tree.rangeSearch(50_000L, 200_000L).products.size(), "old price node removed");
        assertEquals(1, tree.rangeSearch(800_000L, 1_000_000L).products.size(), "new price node present");
        assertTrue(tree.isValidAvl(), "valid AVL after price update");
    }

    private static void testLargeBalancedDataset() {
        List<product> products = data.generateSyntheticProducts(5_000, 99L);
        avl tree = new avl();
        for (product p : products) {
            tree.insert(p);
        }
        assertEquals(5_000, tree.size(), "5000 nodes inserted");
        assertTrue(tree.isValidAvl(), "5000-node tree is strictly balanced AVL");
        assertTrue(tree.getHeight() <= 18, "AVL height stays O(log n)");
        for (int i = 0; i < 1_000; i++) {
            product p = products.get(i);
            assertTrue(tree.delete(p.getPrice(), p.getSku()), "delete node " + p.getSku());
        }
        assertEquals(4_000, tree.size(), "4000 nodes left after deletions");
        assertTrue(tree.isValidAvl(), "remains valid AVL after 1000 deletions");
    }

    private static void testProductInvariantChecker() {
        check checker = new check();
        product valid = new product("OK-1", "Hợp lệ", "Home", 50_000L, 10, 5, TS, TS);
        assertEquals(0, checker.validateProductInvariants(valid).size(), "valid product has 0 errors");
        product invalid = new product("", "", "", -100L, -5, -1, TS, TS);
        assertTrue(checker.validateProductInvariants(invalid).size() >= 5, "invalid product flags all violations");
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("test failed: " + msg);
    }

    private static void assertEquals(long expected, long actual, String msg) {
        if (expected != actual) throw new AssertionError("test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    private static void assertEquals(String expected, String actual, String msg) {
        if (!expected.equals(actual)) throw new AssertionError("test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    public static void main(String[] args) {
        int count = runAll();
        System.out.println("PASS test (" + count + " tests)");
    }
}
