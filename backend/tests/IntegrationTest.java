package stockflow.tests;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import stockflow.members.m4.InventoryService;
import stockflow.shared.ApiException;

/**
 * End-to-end integration tests for StockFlow InventoryService:
 * - Cross-structure sync (HashTable + PriceAVLTree + StockMinHeap + TransactionStack)
 * - Price update removes old AVL node
 * - Stock IN/OUT updates alerts & revenue
 * - Undo reverts stock, heap, and revenue
 * - Failed transaction keeps state unchanged
 * - Deleting product preserves transaction history & blocks unsafe undo
 * - Restart persistence reloads exact saved state & undo stack
 */
public class IntegrationTest {
    public static int runAll() throws Exception {
        int passed = 0;
        testCrudAndAvlPriceSync(); passed++;
        testStockInOutAlertsAndUndoRevenue(); passed++;
        testDeleteProductPreservesHistoryAndBlocksUndo(); passed++;
        testPersistenceAcrossRestart(); passed++;
        testFailedHistoryWriteKeepsStockOnDisk(); passed++;
        testStaleUndoConfirmationRejected(); passed++;
        return passed;
    }

    private static Path createTempWorkDir() throws IOException {
        return Files.createTempDirectory("stockflow-itest-");
    }

    private static void deleteDir(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var stream = Files.walk(dir)) {
            stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        }
    }

    @SuppressWarnings("unchecked")
    private static void testCrudAndAvlPriceSync() throws Exception {
        Path work = createTempWorkDir();
        try {
            InventoryService svc = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            int initialCount = ((Number) svc.getHealth().get("productCount")).intValue();

            // Create product
            svc.createProduct(Map.of(
                    "sku", "IT-SKU-01",
                    "name", "Loa Bluetooth Mini",
                    "category", "Electronics",
                    "price", 450_000L,
                    "stock", 25,
                    "reorderLevel", 8));
            assertEquals(initialCount + 1, ((Number) svc.getHealth().get("productCount")).intValue(), "count +1");

            // Lookup in Hash Table
            Map<String, Object> lookup = svc.lookupProduct(Map.of("sku", "IT-SKU-01"));
            assertTrue(lookup.get("product") != null, "created product found in HashTable");

            // Found in AVL under 400k..500k
            Map<String, Object> range1 = svc.searchByPriceRange(Map.of("minPrice", 440_000L, "maxPrice", 460_000L));
            List<Map<String, Object>> items1 = (List<Map<String, Object>>) range1.get("items");
            assertTrue(containsSku(items1, "IT-SKU-01"), "new product present in AVL at 450k");

            // Update price from 450k -> 9,850,000
            svc.updateProduct(Map.of("sku", "IT-SKU-01", "price", 9_850_000L));

            Map<String, Object> oldRange = svc.searchByPriceRange(Map.of("minPrice", 440_000L, "maxPrice", 460_000L));
            assertTrue(!containsSku((List<Map<String, Object>>) oldRange.get("items"), "IT-SKU-01"),
                    "old price node removed from AVL");

            Map<String, Object> newRange = svc.searchByPriceRange(Map.of("minPrice", 9_800_000L, "maxPrice", 9_900_000L));
            assertTrue(containsSku((List<Map<String, Object>>) newRange.get("items"), "IT-SKU-01"),
                    "new price node present in AVL");

            Map<String, Object> health = svc.getHealth();
            assertTrue((Boolean) health.get("avlBalanced"), "AVL balanced");
            assertTrue((Boolean) health.get("heapValid"), "MinHeap valid");
            assertTrue((Boolean) svc.checkConsistency().get("consistent"), "cross-structure consistency verified after CRUD & price update");
        } finally {
            deleteDir(work);
        }
    }

    @SuppressWarnings("unchecked")
    private static void testStockInOutAlertsAndUndoRevenue() throws Exception {
        Path work = createTempWorkDir();
        try {
            InventoryService svc = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            svc.createProduct(Map.of(
                    "sku", "IT-ALRT-01",
                    "name", "Sạc nhanh 65W",
                    "category", "Electronics",
                    "price", 500_000L,
                    "stock", 10,
                    "reorderLevel", 6));

            Map<String, Object> revBefore = (Map<String, Object>) svc.getRevenueDaily().get("summary");
            long baseRevenue = ((Number) revBefore.get("totalRevenue")).longValue();

            // Stock OUT 7 -> stock drops to 3 (<= reorderLevel 6 -> LOW_STOCK!)
            svc.stockOut(Map.of("sku", "IT-ALRT-01", "quantity", 7, "note", "Bán test"));
            Map<String, Object> alerts = svc.getLowStockAlerts();
            assertTrue(containsSku((List<Map<String, Object>>) alerts.get("lowStock"), "IT-ALRT-01"),
                    "product appears in low-stock alerts after stock out");

            // Revenue increased by 7 * 500,000 = 3,500,000
            Map<String, Object> revAfterSale = (Map<String, Object>) svc.getRevenueDaily().get("summary");
            assertEquals(baseRevenue + 3_500_000L, ((Number) revAfterSale.get("totalRevenue")).longValue(),
                    "revenue increased after OUT");

            // Failed stock out (request 10 when stock is 3) must NOT alter state
            boolean failedOut = false;
            try {
                svc.stockOut(Map.of("sku", "IT-ALRT-01", "quantity", 10));
            } catch (ApiException ex) {
                failedOut = ex.getStatusCode() == 409;
            }
            assertTrue(failedOut, "excessive stock out rejected");
            Map<String, Object> detail = svc.getProductDetail(Map.of("sku", "IT-ALRT-01"));
            assertEquals(3, ((Number) ((Map<String, Object>) detail.get("product")).get("stock")).intValue(),
                    "stock unchanged after failed OUT");

            // Undo the OUT transaction -> stock returns to 10, removed from low-stock alerts, revenue reverts!
            svc.undoLatestTransaction();
            Map<String, Object> alertsAfterUndo = svc.getLowStockAlerts();
            assertTrue(!containsSku((List<Map<String, Object>>) alertsAfterUndo.get("lowStock"), "IT-ALRT-01"),
                    "product leaves low-stock alerts after undo");

            Map<String, Object> revAfterUndo = (Map<String, Object>) svc.getRevenueDaily().get("summary");
            assertEquals(baseRevenue, ((Number) revAfterUndo.get("totalRevenue")).longValue(),
                    "revenue reverted to baseline after undo");
            assertTrue((Boolean) svc.checkConsistency().get("consistent"),
                    "cross-structure consistency verified after stock out, failed tx, and undo");
        } finally {
            deleteDir(work);
        }
    }

    @SuppressWarnings("unchecked")
    private static void testDeleteProductPreservesHistoryAndBlocksUndo() throws Exception {
        Path work = createTempWorkDir();
        try {
            InventoryService svc = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            svc.createProduct(Map.of(
                    "sku", "IT-DEL-01",
                    "name", "Bút cảm ứng",
                    "category", "Accessories",
                    "price", 300_000L,
                    "stock", 15,
                    "reorderLevel", 5));
            svc.stockOut(Map.of("sku", "IT-DEL-01", "quantity", 3, "note", "Xuất trước khi xóa"));

            svc.deleteProduct(Map.of("sku", "IT-DEL-01"));
            assertTrue(svc.lookupProduct(Map.of("sku", "IT-DEL-01")).get("product") == null,
                    "deleted product absent from HashTable");

            // History still contains the transaction for audit trail
            Map<String, Object> hist = svc.getTransactionHistory(Map.of("sku", "IT-DEL-01"));
            List<Map<String, Object>> items = (List<Map<String, Object>>) hist.get("items");
            assertEquals(1, items.size(), "transaction history preserved after product deletion");

            // Undo must be rejected safely because product no longer exists
            boolean undoBlocked = false;
            try {
                svc.undoLatestTransaction();
            } catch (ApiException ex) {
                undoBlocked = ex.getStatusCode() == 409;
            }
            assertTrue(undoBlocked, "undo blocked safely when product deleted");
            boolean reuseBlocked = false;
            try {
                svc.createProduct(Map.of("sku", "IT-DEL-01", "name", "Sản phẩm mới",
                        "category", "Kiểm thử", "price", 1L, "stock", 10));
            } catch (ApiException ex) {
                reuseBlocked = ex.getStatusCode() == 409;
            }
            assertTrue(reuseBlocked, "deleted SKU with history cannot be reused");
            InventoryService restarted = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            try {
                restarted.createProduct(Map.of("sku", "IT-DEL-01", "name", "Sản phẩm mới",
                        "category", "Kiểm thử", "price", 1L, "stock", 10));
                throw new AssertionError("SKU reuse after restart must fail");
            } catch (ApiException ex) {
                assertEquals(409, ex.getStatusCode(), "SKU reuse blocked after restart");
            }
            assertTrue((Boolean) svc.checkConsistency().get("consistent"),
                    "cross-structure consistency verified after delete (no orphan AVL/Heap refs)");
        } finally {
            deleteDir(work);
        }
    }

    @SuppressWarnings("unchecked")
    private static void testPersistenceAcrossRestart() throws Exception {
        Path work = createTempWorkDir();
        try {
            InventoryService firstRun = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            firstRun.createProduct(Map.of(
                    "sku", "IT-PERSIST-01",
                    "name", "Ổ cứng SSD 1TB",
                    "category", "Electronics",
                    "price", 1_990_000L,
                    "stock", 20,
                    "reorderLevel", 5));
            firstRun.stockIn(Map.of("sku", "IT-PERSIST-01", "quantity", 12, "note", "Nhập lô mới"));

            // Simulate full server restart by instantiating a brand new InventoryService on same workDir
            InventoryService restarted = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            Map<String, Object> lookedUp = restarted.lookupProduct(Map.of("sku", "IT-PERSIST-01"));
            Map<String, Object> prod = (Map<String, Object>) lookedUp.get("product");
            assertTrue(prod != null, "product persisted across restart");
            assertEquals(32, ((Number) prod.get("stock")).intValue(), "stock=32 persisted across restart");

            // Undo Stack should have been rebuilt from transactions.csv so Undo works immediately after restart!
            Map<String, Object> undone = restarted.undoLatestTransaction();
            Map<String, Object> prodAfterUndo = (Map<String, Object>) undone.get("product");
            assertEquals(20, ((Number) prodAfterUndo.get("stock")).intValue(), "undo after restart restores stock to 20");
            assertTrue((Boolean) restarted.checkConsistency().get("consistent"),
                    "cross-structure consistency verified after restart & undo");
        } finally {
            deleteDir(work);
        }
    }

    private static void testFailedHistoryWriteKeepsStockOnDisk() throws Exception {
        Path work = createTempWorkDir();
        try {
            InventoryService svc = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            byte[] productsBefore = Files.readAllBytes(work.resolve("products.csv"));
            byte[] historyBefore = Files.readAllBytes(work.resolve("transactions.csv"));
            // Make the second staged CSV unwritable after products have been staged.
            Files.createDirectory(work.resolve("transactions.next.csv.tmp"));
            try {
                svc.stockIn(Map.of("sku", "SF-000001", "quantity", 5));
                throw new AssertionError("CSV write must fail");
            } catch (ApiException ex) {
                assertEquals(500, ex.getStatusCode(), "history save failure reported");
            }
            assertTrue(java.util.Arrays.equals(productsBefore, Files.readAllBytes(work.resolve("products.csv"))),
                    "product CSV unchanged when history save fails");
            assertTrue(java.util.Arrays.equals(historyBefore, Files.readAllBytes(work.resolve("transactions.csv"))),
                    "history CSV unchanged when save fails");
            assertTrue((Boolean) svc.checkConsistency().get("consistent"), "RAM indices rolled back");
            Files.delete(work.resolve("transactions.next.csv.tmp"));
            InventoryService restarted = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            assertTrue((Boolean) restarted.checkConsistency().get("consistent"), "restart after failed save is consistent");
        } finally {
            deleteDir(work);
        }
    }

    @SuppressWarnings("unchecked")
    private static void testStaleUndoConfirmationRejected() throws Exception {
        Path work = createTempWorkDir();
        try {
            InventoryService svc = new InventoryService(Path.of("backend/data/sample/demo-small"), work);
            Map<String, Object> first = svc.stockIn(Map.of("sku", "SF-000001", "quantity", 1));
            String expectedId = (String) ((Map<String, Object>) first.get("transaction")).get("id");
            Map<String, Object> second = svc.stockIn(Map.of("sku", "SF-000001", "quantity", 2));
            Map<String, Object> secondTx = (Map<String, Object>) second.get("transaction");
            try {
                svc.dispatch("transaction_undo", Map.of("expectedId", expectedId));
                throw new AssertionError("stale confirmation must fail");
            } catch (ApiException ex) {
                assertEquals(409, ex.getStatusCode(), "stale undo rejected");
            }
            Map<String, Object> undone = svc.undoLatestTransaction(Map.of("expectedId", secondTx.get("id")));
            assertTrue(secondTx.get("id").equals(((Map<String, Object>) undone.get("undoneTransaction")).get("id")),
                    "only confirmed top transaction undone");
        } finally {
            deleteDir(work);
        }
    }

    private static boolean containsSku(List<Map<String, Object>> items, String sku) {
        for (Map<String, Object> item : items) {
            if (sku.equals(item.get("sku"))) {
                return true;
            }
        }
        return false;
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("IntegrationTest failed: " + msg);
    }

    private static void assertEquals(long expected, long actual, String msg) {
        if (expected != actual) throw new AssertionError("IntegrationTest failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    public static void main(String[] args) throws Exception {
        int count = runAll();
        System.out.println("PASS IntegrationTest (" + count + " tests)");
    }
}
