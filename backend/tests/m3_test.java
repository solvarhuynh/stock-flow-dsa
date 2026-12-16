package stockflow.tests;

import java.util.List;
import java.util.Map;
import stockflow.members.m3.demo;
import stockflow.members.m3.revenue;
import stockflow.members.m3.stack;
import stockflow.members.m3.transactions;
import stockflow.shared.api_error;
import stockflow.shared.product;
import stockflow.shared.transaction;
import stockflow.shared.transaction_status;
import stockflow.shared.transaction_type;

public class m3_test {
    private static final String TS = "2026-03-10T10:00:00";

    public static int runAll() {
        int passed = 0;
        runCase("Stack LIFO: push, peek, pop và trạng thái rỗng", m3_test::testStackPushPopPeek); passed++;
        runCase("Nhập / xuất: tồn kho, giá trị và số giao dịch", m3_test::testStockInAndStockOut); passed++;
        runCase("Xuất vượt tồn: từ chối 409, giữ nguyên tồn và lịch sử", m3_test::testStockOutExceedsStockRejected); passed++;
        runCase("Undo xuất rồi nhập: khôi phục tồn, giữ lịch sử", m3_test::testUndoInAndUndoOut); passed++;
        runCase("Undo không hợp lệ: Stack rỗng hoặc sản phẩm đã xóa", m3_test::testUndoEmptyStackAndDeletedProduct); passed++;
        runCase("Doanh thu: giá lúc bán, bỏ qua nhập và giao dịch đã Undo", m3_test::testRevenueSnapshotAndUndoExclusion); passed++;
        runCase("Demo: giữ đúng ảnh chụp trước / sau Undo và đầu vào tùy chỉnh", m3_test::testDemoSnapshots); passed++;
        return passed;
    }

    private static void runCase(String name, Runnable test) {
        try {
            test.run();
            System.out.println("[ĐẠT] " + name);
        } catch (AssertionError | RuntimeException ex) {
            System.out.println("[LỖI] " + name);
            throw ex;
        }
    }

    private static void testDemoSnapshots() {
        Map<String, Object> result = demo.runDemo(Map.of());
        Map<?, ?> before = (Map<?, ?>) result.get("recordedOutBeforeUndo");
        Map<?, ?> after = (Map<?, ?>) result.get("undoneTransaction");
        assertEquals("ACTIVE", (String) before.get("status"), "snapshot before Undo stays ACTIVE");
        assertEquals("UNDONE", (String) after.get("status"), "history after Undo is UNDONE");
        assertEquals(2, ((Number) ((Map<?, ?>) result.get("stackBeforeUndo")).get("size")).intValue(), "stack before Undo");
        assertEquals(1, ((Number) ((Map<?, ?>) result.get("stackSnapshot")).get("size")).intValue(), "stack after Undo");
        assertEquals(35, ((Number) ((Map<?, ?>) result.get("finalProduct")).get("stock")).intValue(), "final stock");
        Map<?, ?> rejected = (Map<?, ?>) result.get("rejectedStockOut");
        for (String key : List.of("stock", "history", "stack")) {
            assertEquals(((Number) rejected.get(key + "Before")).longValue(),
                    ((Number) rejected.get(key + "After")).longValue(), "rejection preserves " + key);
        }

        Map<String, Object> noUndo = demo.runDemo(Map.of("inQuantity", 2, "outQuantity", 3, "undo", false));
        assertTrue(noUndo.get("undoneTransaction") == null, "undo=false skips Undo");
        assertEquals(19, ((Number) ((Map<?, ?>) noUndo.get("finalProduct")).get("stock")).intValue(), "custom quantities applied");
        assertEquals(2_850_000L, ((Number) ((Map<?, ?>) noUndo.get("revenueAfterUndo")).get("totalRevenue")).longValue(), "revenue kept without Undo");
        String presentation = stockflow.app.console.format("m3", noUndo);
        assertTrue(presentation.contains("BỎ QUA UNDO"), "presentation reflects undo=false");
    }

    private static void testStackPushPopPeek() {
        stack stack = new stack();
        assertTrue(stack.isEmpty(), "new stack is empty");
        assertTrue(stack.peek() == null, "peek empty is null");
        assertTrue(stack.pop() == null, "pop empty is null");
        transaction t1 = new transaction("TXN-1", "A", "Item A", transaction_type.IN, 5, 10_000, 50_000, 0, 5, TS, "", transaction_status.ACTIVE);
        transaction t2 = new transaction("TXN-2", "A", "Item A", transaction_type.OUT, 2, 10_000, 20_000, 5, 3, TS, "", transaction_status.ACTIVE);
        stack.push(t1);
        stack.push(t2);
        assertEquals(2, stack.size(), "stack size 2");
        assertEquals("TXN-2", stack.peek().getId(), "LIFO peek returns TXN-2");
        assertEquals("TXN-2", stack.pop().getId(), "LIFO pop returns TXN-2");
        assertEquals("TXN-1", stack.pop().getId(), "LIFO pop returns TXN-1");
        assertTrue(stack.isEmpty(), "stack empty after popping all");
    }

    private static void testStockInAndStockOut() {
        product p = new product("P1", "Chuột", "Electronics", 200_000L, 10, 3, TS, TS);
        transactions svc = new transactions();
        transaction inTx = svc.recordStockIn(p, 5, "Nhập thêm");
        assertEquals(15, p.getStock(), "stock increased to 15");
        assertEquals(10, inTx.getStockBefore(), "stockBefore = 10");
        assertEquals(15, inTx.getStockAfter(), "stockAfter = 15");
        transaction outTx = svc.recordStockOut(p, 4, "Bán lẻ");
        assertEquals(11, p.getStock(), "stock decreased to 11");
        assertEquals(800_000L, outTx.getTotalAmount(), "totalAmount = 4 * 200k");
        assertEquals(2, svc.getUndoStack().size(), "2 transactions in stack");
    }

    private static void testStockOutExceedsStockRejected() {
        product p = new product("P2", "Tai nghe", "Electronics", 300_000L, 3, 2, TS, TS);
        transactions svc = new transactions();
        boolean rejected = false;
        try {
            svc.recordStockOut(p, 5, "Xuất vượt tồn");
        } catch (api_error ex) {
            rejected = ex.getStatusCode() == 409;
        }
        assertTrue(rejected, "stock out > stock rejected with 409");
        assertEquals(3, p.getStock(), "stock unchanged after failed transaction");
        assertEquals(0, svc.getAllHistory().size(), "no transaction recorded on failure");
    }

    private static void testUndoInAndUndoOut() {
        product p = new product("P3", "Đèn LED", "Home", 150_000L, 10, 2, TS, TS);
        transactions svc = new transactions();
        svc.recordStockIn(p, 8, "Nhập");
        svc.recordStockOut(p, 3, "Xuất");
        assertEquals(15, p.getStock(), "stock 10 + 8 - 3 = 15");

        // Undo OUT (+3 -> 18)
        transaction undoneOut = svc.undoLatest(p);
        assertEquals(transaction_status.UNDONE.name(), undoneOut.getStatus().name(), "OUT marked UNDONE");
        assertEquals(18, p.getStock(), "stock restored to 18 after undoing OUT");
        assertEquals(1, svc.getUndoStack().size(), "1 transaction remaining in stack");

        // Undo IN (-8 -> 10)
        transaction undoneIn = svc.undoLatest(p);
        assertEquals(transaction_status.UNDONE.name(), undoneIn.getStatus().name(), "IN marked UNDONE");
        assertEquals(10, p.getStock(), "stock restored to 10 after undoing IN");
        assertEquals(0, svc.getUndoStack().size(), "stack now empty");
        assertEquals(2, svc.getAllHistory().size(), "audit trail preserved in history");
    }

    private static void testUndoEmptyStackAndDeletedProduct() {
        transactions svc = new transactions();
        boolean emptyRejected = false;
        try {
            svc.undoLatest(null);
        } catch (api_error ex) {
            emptyRejected = ex.getStatusCode() == 409;
        }
        assertTrue(emptyRejected, "undo on empty stack rejected");
        product p = new product("P4", "Sản phẩm xóa", "Home", 100_000L, 5, 1, TS, TS);
        svc.recordStockIn(p, 5, "Nhập");
        boolean deletedRejected = false;
        try {
            svc.undoLatest(null);
        } catch (api_error ex) {
            deletedRejected = ex.getStatusCode() == 409;
        }
        assertTrue(deletedRejected, "undo on deleted product rejected");
        assertEquals(1, svc.getUndoStack().size(), "stack not popped when undo fails");
    }

    private static void testRevenueSnapshotAndUndoExclusion() {
        product p = new product("P5", "Màn hình", "Electronics", 2_000_000L, 10, 2, TS, TS);
        transactions svc = new transactions();
        revenue rev = new revenue();
        svc.recordStockIn(p, 5, "Nhập kho"); // Must NOT count toward revenue
        svc.recordStockOut(p, 2, "Bán lần 1"); // 4,000,000 VND
        // Change product price AFTER sale — past revenue must stay 4,000,000!
        p.setPrice(3_000_000L);
        svc.recordStockOut(p, 1, "Bán lần 2"); // 3,000,000 VND

        Map<String, Object> beforeUndo = rev.buildSummary(svc.getAllHistory(), List.of(p));
        assertEquals(7_000_000L, ((Number) beforeUndo.get("totalRevenue")).longValue(), "revenue = 4M + 3M using snapshot prices");

        // Undo latest OUT (3,000,000) -> revenue drops back to 4,000,000
        svc.undoLatest(p);
        Map<String, Object> afterUndo = rev.buildSummary(svc.getAllHistory(), List.of(p));
        assertEquals(4_000_000L, ((Number) afterUndo.get("totalRevenue")).longValue(), "undone OUT excluded from revenue");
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
        System.out.println("M3: " + count + "/" + count + " ca kiểm thử ĐẠT.");
    }
}
