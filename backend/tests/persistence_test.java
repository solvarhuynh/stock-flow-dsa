package stockflow.tests;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import stockflow.app.inventory;
import stockflow.shared.api_error;

import static stockflow.tests.integration.*;

// Kiểm thử restart, lỗi ghi CSV và xác nhận Undo đã cũ.
public class persistence_test {
    @SuppressWarnings("unchecked")
    static void testPersistenceAcrossRestart() throws Exception {
        Path work = createTempWorkDir();
        try {
            inventory firstRun = new inventory(Path.of("data/sample/demo-small"), work);
            firstRun.createProduct(Map.of(
                    "sku", "IT-PERSIST-01",
                    "name", "Ổ cứng SSD 1TB",
                    "category", "Electronics",
                    "price", 1_990_000L,
                    "stock", 20,
                    "reorderLevel", 5));
            firstRun.stockIn(Map.of("sku", "IT-PERSIST-01", "quantity", 12, "note", "Nhập lô mới"));

            // Simulate full server restart by instantiating a brand new inventory on same workDir
            inventory restarted = new inventory(Path.of("data/sample/demo-small"), work);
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

    static void testFailedHistoryWriteKeepsStockOnDisk() throws Exception {
        Path work = createTempWorkDir();
        try {
            inventory svc = new inventory(Path.of("data/sample/demo-small"), work);
            byte[] productsBefore = Files.readAllBytes(work.resolve("products.csv"));
            byte[] historyBefore = Files.readAllBytes(work.resolve("transactions.csv"));
            // Make the second staged CSV unwritable after products have been staged.
            Files.createDirectory(work.resolve("transactions.next.csv.tmp"));
            try {
                svc.stockIn(Map.of("sku", "SF-000001", "quantity", 5));
                throw new AssertionError("CSV write must fail");
            } catch (api_error ex) {
                assertEquals(500, ex.getStatusCode(), "history save failure reported");
            }
            assertTrue(java.util.Arrays.equals(productsBefore, Files.readAllBytes(work.resolve("products.csv"))),
                    "product CSV unchanged when history save fails");
            assertTrue(java.util.Arrays.equals(historyBefore, Files.readAllBytes(work.resolve("transactions.csv"))),
                    "history CSV unchanged when save fails");
            assertTrue((Boolean) svc.checkConsistency().get("consistent"), "RAM indices rolled back");
            Files.delete(work.resolve("transactions.next.csv.tmp"));
            inventory restarted = new inventory(Path.of("data/sample/demo-small"), work);
            assertTrue((Boolean) restarted.checkConsistency().get("consistent"), "restart after failed save is consistent");
        } finally {
            deleteDir(work);
        }
    }

    @SuppressWarnings("unchecked")
    static void testStaleUndoConfirmationRejected() throws Exception {
        Path work = createTempWorkDir();
        try {
            inventory svc = new inventory(Path.of("data/sample/demo-small"), work);
            Map<String, Object> first = svc.stockIn(Map.of("sku", "SF-000001", "quantity", 1));
            String expectedId = (String) ((Map<String, Object>) first.get("transaction")).get("id");
            Map<String, Object> second = svc.stockIn(Map.of("sku", "SF-000001", "quantity", 2));
            Map<String, Object> secondTx = (Map<String, Object>) second.get("transaction");
            try {
                svc.dispatch("transaction_undo", Map.of("expectedId", expectedId));
                throw new AssertionError("stale confirmation must fail");
            } catch (api_error ex) {
                assertEquals(409, ex.getStatusCode(), "stale undo rejected");
            }
            Map<String, Object> undone = svc.undoLatestTransaction(Map.of("expectedId", secondTx.get("id")));
            assertTrue(secondTx.get("id").equals(((Map<String, Object>) undone.get("undoneTransaction")).get("id")),
                    "only confirmed top transaction undone");
        } finally {
            deleteDir(work);
        }
    }
}
