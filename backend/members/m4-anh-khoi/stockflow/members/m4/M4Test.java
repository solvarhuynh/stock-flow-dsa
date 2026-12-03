package stockflow.members.m4;

import java.util.List;
import java.util.Map;
import stockflow.shared.DataGenerator;
import stockflow.shared.Product;

/**
 * Unit tests for M4 - StockMinHeap and AlertService.
 */
public class M4Test {
    private static final String TS = "2026-01-01T00:00:00";

    public static int runAll() {
        int passed = 0;
        testInsertPeekExtract(); passed++;
        testTieBreakBySku(); passed++;
        testUpdateAndRemove(); passed++;
        testTopKNonDestructive(); passed++;
        testAlertServiceSeparation(); passed++;
        testLargeHeapInvariant(); passed++;
        return passed;
    }

    private static Product prod(String sku, int stock, int reorder) {
        return new Product(sku, "Name " + sku, "Cat", 100_000L, stock, reorder, TS, TS);
    }

    private static void testInsertPeekExtract() {
        StockMinHeap heap = new StockMinHeap();
        heap.insert(prod("P1", 50, 10));
        heap.insert(prod("P2", 5, 10));
        heap.insert(prod("P3", 20, 10));
        heap.insert(prod("P4", 0, 10));

        assertEquals("P4", heap.peek().getSku(), "root has min stock 0");
        assertEquals("P4", heap.extractMin().getSku(), "extract 1 = P4");
        assertEquals("P2", heap.extractMin().getSku(), "extract 2 = P2");
        assertEquals("P3", heap.extractMin().getSku(), "extract 3 = P3");
        assertEquals("P1", heap.extractMin().getSku(), "extract 4 = P1");
        assertTrue(heap.isEmpty(), "heap empty");
    }

    private static void testTieBreakBySku() {
        StockMinHeap heap = new StockMinHeap();
        heap.insert(prod("SKU-C", 10, 5));
        heap.insert(prod("SKU-A", 10, 5));
        heap.insert(prod("SKU-B", 10, 5));

        assertEquals("SKU-A", heap.extractMin().getSku(), "tie-break A first");
        assertEquals("SKU-B", heap.extractMin().getSku(), "tie-break B second");
        assertEquals("SKU-C", heap.extractMin().getSku(), "tie-break C third");
    }

    private static void testUpdateAndRemove() {
        StockMinHeap heap = new StockMinHeap();
        Product p1 = prod("A", 10, 5);
        Product p2 = prod("B", 30, 5);
        Product p3 = prod("C", 20, 5);
        heap.insert(p1);
        heap.insert(p2);
        heap.insert(p3);
        assertEquals("A", heap.peek().getSku(), "A is min initially");

        // Update B stock down to 2 -> B becomes root
        p2.setStock(2);
        assertTrue(heap.update(p2), "update B succeeded");
        assertEquals("B", heap.peek().getSku(), "B is new min after decrease");
        assertTrue(heap.isValidMinHeap(), "heap invariant holds after decrease");

        // Update B stock up to 50 -> A becomes root again
        p2.setStock(50);
        assertTrue(heap.update(p2), "update B up succeeded");
        assertEquals("A", heap.peek().getSku(), "A is min after B increases");
        assertTrue(heap.isValidMinHeap(), "heap invariant holds after increase");

        // Remove A -> C becomes root
        assertTrue(heap.remove("A"), "remove A succeeded");
        assertEquals(2, heap.size(), "size is 2");
        assertEquals("C", heap.peek().getSku(), "C is new min after removing A");
        assertTrue(heap.isValidMinHeap(), "heap invariant holds after remove");
    }

    private static void testTopKNonDestructive() {
        StockMinHeap heap = new StockMinHeap();
        for (int i = 20; i >= 1; i--) {
            heap.insert(prod(String.format("P-%02d", i), i * 3, 10));
        }
        List<Product> top5 = heap.getTopK(5);
        assertEquals(5, top5.size(), "topK returns 5");
        assertEquals(20, heap.size(), "main heap size untouched after getTopK");
        assertTrue(heap.isValidMinHeap(), "main heap invariant untouched");
        assertEquals("P-01", top5.get(0).getSku(), "1st lowest is P-01");
        assertEquals("P-05", top5.get(4).getSku(), "5th lowest is P-05");
    }

    private static void testAlertServiceSeparation() {
        StockMinHeap heap = new StockMinHeap();
        Product out = prod("OUT-1", 0, 10);
        Product low = prod("LOW-1", 8, 15);
        Product okButSmall = prod("OK-1", 5, 2); // stock=5 > reorderLevel=2, so in Top K but NOT threshold alert!
        List<Product> all = List.of(out, low, okButSmall);
        for (Product p : all) heap.insert(p);

        AlertService alerts = new AlertService(heap);
        List<Product> top2 = alerts.getTopLowestStock(2);
        assertEquals("OUT-1", top2.get(0).getSku(), "top2[0] = OUT-1");
        assertEquals("OK-1", top2.get(1).getSku(), "top2[1] = OK-1 (stock 5 < 8)");

        Map<String, Object> threshold = alerts.buildThresholdAlerts(all);
        assertEquals(1, ((Number) threshold.get("outOfStockCount")).intValue(), "1 out-of-stock");
        assertEquals(1, ((Number) threshold.get("lowStockCount")).intValue(), "1 low-stock (OK-1 excluded)");
    }

    private static void testLargeHeapInvariant() {
        List<Product> products = DataGenerator.generateSyntheticProducts(5_000, 77L);
        StockMinHeap heap = new StockMinHeap();
        for (Product p : products) {
            heap.insert(p);
        }
        assertEquals(5_000, heap.size(), "5000 items in heap");
        assertTrue(heap.isValidMinHeap(), "valid min heap on 5000 items");
        List<Product> top10 = heap.getTopK(10);
        for (int i = 1; i < top10.size(); i++) {
            assertTrue(top10.get(i - 1).getStock() <= top10.get(i).getStock(), "top10 ascending");
        }
        for (int i = 0; i < 500; i++) {
            Product p = products.get(i);
            p.setStock(p.getStock() + 17);
            assertTrue(heap.update(p), "update " + p.getSku());
        }
        assertTrue(heap.isValidMinHeap(), "valid after 500 updates");
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("M4Test failed: " + msg);
    }

    private static void assertEquals(long expected, long actual, String msg) {
        if (expected != actual) throw new AssertionError("M4Test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    private static void assertEquals(String expected, String actual, String msg) {
        if (!expected.equals(actual)) throw new AssertionError("M4Test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    public static void main(String[] args) {
        int count = runAll();
        System.out.println("PASS M4Test (" + count + " tests)");
    }
}
