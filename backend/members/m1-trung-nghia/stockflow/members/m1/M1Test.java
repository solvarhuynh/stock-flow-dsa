package stockflow.members.m1;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import stockflow.shared.ApiException;
import stockflow.shared.DataGenerator;
import stockflow.shared.Product;

/**
 * Unit tests for M1 - ProductHashTable, ProductService, and ProductCsvStorage.
 */
public class M1Test {
    public static int runAll() throws Exception {
        int passed = 0;
        testPutGetRemove(); passed++;
        testCollisionChaining(); passed++;
        testDuplicateSkuValidation(); passed++;
        testAutomaticRehash(); passed++;
        testLargeDataset(); passed++;
        testCsvRoundtripUnicodeAndQuotes(); passed++;
        return passed;
    }

    private static void testPutGetRemove() {
        ProductHashTable table = new ProductHashTable(8, 0.75);
        Product p1 = new Product("SF-001", "Bàn phím cơ", "Electronics", 1_250_000L, 40, 10, "2026-01-01T00:00:00", "2026-01-01T00:00:00");
        Product p2 = new Product("SF-002", "Chuột không dây", "Electronics", 450_000L, 25, 5, "2026-01-01T00:00:00", "2026-01-01T00:00:00");

        table.put(p1);
        table.put(p2);
        assertEquals(2, table.size(), "size after 2 inserts");
        assertTrue(table.get("sf-001") != null, "case-insensitive lookup");
        assertEquals("Bàn phím cơ", table.get("SF-001").getName(), "name matches");

        Product removed = table.remove("SF-001");
        assertTrue(removed != null, "removed product returned");
        assertEquals(1, table.size(), "size after remove");
        assertTrue(table.get("SF-001") == null, "removed product no longer found");
    }

    private static void testCollisionChaining() {
        // Use small capacity and high threshold to force collisions in the same buckets
        ProductHashTable table = new ProductHashTable(4, 10.0);
        for (int i = 0; i < 20; i++) {
            String sku = "COL-" + i;
            table.put(new Product(sku, "Item " + i, "Test", 10_000L * (i + 1), i + 1, 5, "2026-01-01T00:00:00", "2026-01-01T00:00:00"));
        }
        assertEquals(20, table.size(), "all 20 colliding entries stored");
        assertTrue(table.getCollisionBucketsCount() > 0, "collisions occurred");
        for (int i = 0; i < 20; i++) {
            Product found = table.get("COL-" + i);
            assertTrue(found != null && found.getName().equals("Item " + i), "colliding item retrievable: COL-" + i);
        }
        // Delete middle of chain
        assertTrue(table.remove("COL-10") != null, "remove from chain");
        assertTrue(table.get("COL-10") == null, "deleted colliding item absent");
        assertEquals(19, table.size(), "size decremented");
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

    private static void testAutomaticRehash() {
        ProductHashTable table = new ProductHashTable(4, 0.75);
        int initialCap = table.capacity();
        for (int i = 0; i < 100; i++) {
            table.put(new Product("RH-" + i, "Item " + i, "Cat", 50_000L, 10, 5, "2026-01-01T00:00:00", "2026-01-01T00:00:00"));
        }
        assertTrue(table.capacity() > initialCap, "capacity grew via rehash");
        assertTrue(table.getRehashCount() >= 4, "multiple rehashes occurred");
        assertTrue(table.loadFactor() <= 0.75, "load factor maintained <= 0.75");
        for (int i = 0; i < 100; i++) {
            assertTrue(table.get("RH-" + i) != null, "item intact after rehash: RH-" + i);
        }
    }

    private static void testLargeDataset() {
        List<Product> products = DataGenerator.generateSyntheticProducts(10_000, 42L);
        ProductHashTable table = new ProductHashTable();
        for (Product p : products) {
            table.put(p);
        }
        assertEquals(10_000, table.size(), "10,000 products inserted");
        for (int i = 0; i < 10_000; i += 97) {
            Product expected = products.get(i);
            Product actual = table.get(expected.getSku());
            assertTrue(actual != null && actual.getPrice() == expected.getPrice(), "large dataset lookup matches");
        }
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
