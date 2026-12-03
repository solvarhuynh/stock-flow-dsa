package stockflow.members.m1;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import stockflow.shared.ApiException;
import stockflow.shared.DataGenerator;
import stockflow.shared.Product;

/**
 * Unit tests for M1 - ProductHashTable, ProductService, ProductCsvStorage,
 * DataConsistencyChecker, and 100,000-product scale verification.
 */
public class M1Test {
    private static final String TS = "2026-01-01T00:00:00";

    public static int runAll() throws Exception {
        int passed = 0;
        testInsertUpdateGetRemove(); passed++;
        testCollisionChainingAndDistribution(); passed++;
        testDuplicateSkuValidation(); passed++;
        testAutomaticRehashAndTransitionRecord(); passed++;
        testProductInvariantChecker(); passed++;
        testLargeDataset100k(); passed++;
        testCsvRoundtripUnicodeAndQuotes(); passed++;
        return passed;
    }

    private static void testInsertUpdateGetRemove() {
        ProductHashTable table = new ProductHashTable(8, 0.75);
        Product p1 = new Product("SF-001", "Bàn phím cơ", "Electronics", 1_250_000L, 40, 10, TS, TS);
        Product p2 = new Product("SF-002", "Chuột không dây", "Electronics", 450_000L, 25, 5, TS, TS);

        assertTrue(table.insertIfAbsent(p1), "insertIfAbsent new key returns true");
        assertTrue(!table.insertIfAbsent(p1), "insertIfAbsent duplicate key returns false");
        table.put(p2);
        assertEquals(2, table.size(), "size after 2 inserts");
        assertTrue(table.get("sf-001") != null, "case-insensitive lookup");

        Product updatedP1 = new Product("SF-001", "Bàn phím cơ Pro", "Electronics", 1_450_000L, 35, 10, TS, TS);
        assertTrue(table.update(updatedP1), "update existing returns true");
        assertEquals("Bàn phím cơ Pro", table.get("SF-001").getName(), "updated name matches");
        assertTrue(!table.update(new Product("SF-999", "Missing", "Cat", 10_000L, 1, 1, TS, TS)),
                "update missing SKU returns false");

        Product removed = table.remove("SF-001");
        assertTrue(removed != null, "removed product returned");
        assertEquals(1, table.size(), "size after remove");
        assertTrue(table.get("SF-001") == null, "removed product absent");
    }

    private static void testCollisionChainingAndDistribution() {
        ProductHashTable table = new ProductHashTable(4, 10.0);
        // Also test exact djb2 collision pair ("0Q" and "10")
        assertEquals(ProductHashTable.computeHash("SF-0Q"), ProductHashTable.computeHash("SF-10"),
                "djb2 collision pair hashes identically");
        table.put(new Product("SF-0Q", "Item 0Q", "Test", 100_000L, 5, 2, TS, TS));
        table.put(new Product("SF-10", "Item 10", "Test", 200_000L, 6, 2, TS, TS));
        for (int i = 0; i < 18; i++) {
            table.put(new Product("COL-" + i, "Item " + i, "Test", 10_000L * (i + 1), i + 1, 5, TS, TS));
        }
        assertEquals(20, table.size(), "all 20 entries stored");
        assertTrue(table.getCollisionBucketsCount() > 0, "collisions recorded");
        assertTrue(table.getCollisionEntriesCount() > 0, "collision entries > 0");
        Map<String, Integer> dist = table.getChainLengthDistribution();
        assertTrue(!dist.isEmpty(), "chain length distribution computed");

        assertEquals("Item 0Q", table.get("SF-0Q").getName(), "colliding key SF-0Q found");
        assertEquals("Item 10", table.get("SF-10").getName(), "colliding key SF-10 found");
        assertTrue(table.remove("SF-0Q") != null, "delete head/middle colliding node");
        assertEquals("Item 10", table.get("SF-10").getName(), "sibling colliding node remains intact");
    }

    private static void testDuplicateSkuValidation() {
        ProductHashTable table = new ProductHashTable();
        ProductService service = new ProductService(table);
        Product created = service.validateAndBuildNew("DUP-01", "Sản phẩm A", "Home", 100_000L, 10, 2);
        table.put(created);

        boolean threwConflict = false;
        try {
            service.validateAndBuildNew("dup-01", "Sản phẩm B", "Home", 200_000L, 5, 2);
        } catch (ApiException ex) {
            threwConflict = ex.getStatusCode() == 409;
        }
        assertTrue(threwConflict, "duplicate SKU throws 409 Conflict");
    }

    private static void testAutomaticRehashAndTransitionRecord() {
        ProductHashTable table = new ProductHashTable(4, 0.75);
        for (int i = 0; i < 100; i++) {
            table.put(new Product("RH-" + i, "Item " + i, "Cat", 50_000L, 10, 5, TS, TS));
        }
        assertTrue(table.capacity() > 4, "capacity grew via rehash");
        assertTrue(table.getRehashCount() >= 4, "multiple rehashes occurred");
        assertTrue(table.loadFactor() <= 0.75, "load factor maintained <= 0.75");
        ProductHashTable.RehashRecord last = table.getLastRehash();
        assertTrue(last != null && last.newCapacity > last.oldCapacity, "last rehash transition recorded");
        for (int i = 0; i < 100; i++) {
            assertTrue(table.get("RH-" + i) != null, "item intact after rehash: RH-" + i);
        }
    }

    private static void testProductInvariantChecker() {
        DataConsistencyChecker checker = new DataConsistencyChecker();
        Product valid = new Product("OK-1", "Hợp lệ", "Home", 50_000L, 10, 5, TS, TS);
        assertEquals(0, checker.validateProductInvariants(valid).size(), "valid product has 0 errors");

        Product invalid = new Product("", "", "", -100L, -5, -1, TS, TS);
        assertTrue(checker.validateProductInvariants(invalid).size() >= 5, "invalid product flags all violations");
    }

    private static void testLargeDataset100k() {
        List<Product> products = DataGenerator.generateSyntheticProducts(100_000, 42L);
        ProductHashTable table = new ProductHashTable();
        for (Product p : products) {
            table.put(p);
        }
        assertEquals(100_000, table.size(), "100,000 products inserted");
        assertTrue(table.loadFactor() <= 0.75, "load factor <= 0.75 at 100k");
        assertTrue(table.getMaxChainLength() <= 15, "max chain length stays well bounded at 100k");

        for (int i = 0; i < 100_000; i += 499) {
            Product expected = products.get(i);
            Product actual = table.get(expected.getSku());
            assertTrue(actual != null && actual.getPrice() == expected.getPrice(), "100k hit lookup matches");
        }
        assertTrue(table.get("SF-NOT-EXIST-999999") == null, "100k miss lookup returns null");
    }

    private static void testCsvRoundtripUnicodeAndQuotes() throws Exception {
        Path temp = Files.createTempFile("stockflow-m1-", ".csv");
        try {
            ProductCsvStorage storage = new ProductCsvStorage();
            List<Product> items = List.of(
                    new Product("VN-01", "Cà phê \"Đặc biệt\", rang mộc", "Đồ uống, Thực phẩm", 185_000L, 50, 10, "2026-03-01T09:00:00", "2026-03-01T09:00:00"),
                    new Product("VN-02", "Đèn bàn LED chống cận", "Gia dụng", 320_000L, 0, 5, "2026-03-01T09:00:00", "2026-03-01T09:00:00")
            );
            storage.save(temp, items);
            List<Product> reloaded = storage.load(temp);
            assertEquals(2, reloaded.size(), "CSV roundtrip count");
            assertEquals("Cà phê \"Đặc biệt\", rang mộc", reloaded.get(0).getName(), "CSV preserves quotes, commas, Unicode");
            assertEquals("Đồ uống, Thực phẩm", reloaded.get(0).getCategory(), "CSV preserves category comma & Unicode");
            assertEquals(185_000L, reloaded.get(0).getPrice(), "CSV preserves long VND price");
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("M1Test failed: " + msg);
    }

    private static void assertEquals(long expected, long actual, String msg) {
        if (expected != actual) throw new AssertionError("M1Test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    private static void assertEquals(String expected, String actual, String msg) {
        if (!expected.equals(actual)) throw new AssertionError("M1Test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    public static void main(String[] args) throws Exception {
        int count = runAll();
        System.out.println("PASS M1Test (" + count + " tests)");
    }
}
