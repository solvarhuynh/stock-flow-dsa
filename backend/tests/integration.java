package stockflow.tests;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import stockflow.app.inventory;
import stockflow.shared.api_error;

// Kiểm thử CRUD, chỉ mục giá, tồn kho, doanh thu và xóa sản phẩm.
public class integration {
    public static int runAll() throws Exception {
        int passed = 0;
        testCrudAndAvlPriceSync(); passed++;
        testStockInOutAlertsAndUndoRevenue(); passed++;
        testDeleteProductPreservesHistoryAndBlocksUndo(); passed++;
        persistence_test.testPersistenceAcrossRestart(); passed++;
        persistence_test.testFailedHistoryWriteKeepsStockOnDisk(); passed++;
        persistence_test.testStaleUndoConfirmationRejected(); passed++;
        return passed;
    }

    static Path createTempWorkDir() throws IOException {
        return Files.createTempDirectory("stockflow-itest-");
    }

    static void deleteDir(Path dir) throws IOException {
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
            inventory svc = new inventory(Path.of("data/sample/demo-small"), work);
            int initialCount = ((Number) svc.getHealth().get("productCount")).intValue();

            svc.createProduct(Map.of(
                    "sku", "IT-SKU-01", "name", "Loa Bluetooth Mini",
                    "category", "Electronics", "price", 450_000L,
                    "stock", 25, "reorderLevel", 8));
            assertEquals(initialCount + 1, ((Number) svc.getHealth().get("productCount")).intValue(), "count +1");
            Map<String, Object> lookup = svc.lookupProduct(Map.of("sku", "IT-SKU-01"));
            assertTrue(lookup.get("product") != null, "created product found in HashTable");
            Map<String, Object> range1 = svc.searchByPriceRange(Map.of("minPrice", 440_000L, "maxPrice", 460_000L));
            List<Map<String, Object>> items1 = (List<Map<String, Object>>) range1.get("items");
            assertTrue(containsSku(items1, "IT-SKU-01"), "new product present in AVL at 450k");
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
            inventory svc = new inventory(Path.of("data/sample/demo-small"), work);
            svc.createProduct(Map.of(
                    "sku", "IT-ALRT-01", "name", "Sạc nhanh 65W",
                    "category", "Electronics", "price", 500_000L,
                    "stock", 10, "reorderLevel", 6));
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
            } catch (api_error ex) {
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
            inventory svc = new inventory(Path.of("data/sample/demo-small"), work);
            svc.createProduct(Map.of(
                    "sku", "IT-DEL-01", "name", "Bút cảm ứng",
                    "category", "Accessories", "price", 300_000L,
                    "stock", 15, "reorderLevel", 5));
            svc.stockOut(Map.of("sku", "IT-DEL-01", "quantity", 3, "note", "Xuất trước khi xóa"));
            svc.deleteProduct(Map.of("sku", "IT-DEL-01"));
            assertTrue(svc.lookupProduct(Map.of("sku", "IT-DEL-01")).get("product") == null,
                    "deleted product absent from HashTable");
            Map<String, Object> hist = svc.getTransactionHistory(Map.of("sku", "IT-DEL-01"));
            List<Map<String, Object>> items = (List<Map<String, Object>>) hist.get("items");
            assertEquals(1, items.size(), "transaction history preserved after product deletion");
            boolean undoBlocked = false;
            try {
                svc.undoLatestTransaction();
            } catch (api_error ex) {
                undoBlocked = ex.getStatusCode() == 409;
            }
            assertTrue(undoBlocked, "undo blocked safely when product deleted");
            boolean reuseBlocked = false;
            try {
                svc.createProduct(Map.of("sku", "IT-DEL-01", "name", "Sản phẩm mới",
                        "category", "Kiểm thử", "price", 1L, "stock", 10));
            } catch (api_error ex) {
                reuseBlocked = ex.getStatusCode() == 409;
            }
            assertTrue(reuseBlocked, "deleted SKU with history cannot be reused");
            inventory restarted = new inventory(Path.of("data/sample/demo-small"), work);
            try {
                restarted.createProduct(Map.of("sku", "IT-DEL-01", "name", "Sản phẩm mới",
                        "category", "Kiểm thử", "price", 1L, "stock", 10));
                throw new AssertionError("SKU reuse after restart must fail");
            } catch (api_error ex) {
                assertEquals(409, ex.getStatusCode(), "SKU reuse blocked after restart");
            }
            assertTrue((Boolean) svc.checkConsistency().get("consistent"),
                    "cross-structure consistency verified after delete (no orphan AVL/Heap refs)");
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

    static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("integration failed: " + msg);
    }

    static void assertEquals(long expected, long actual, String msg) {
        if (expected != actual) throw new AssertionError("integration failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    public static void main(String[] args) throws Exception {
        int count = runAll();
        System.out.println("PASS integration (" + count + " tests)");
    }
}
