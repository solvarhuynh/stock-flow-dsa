package stockflow.members.m3;

import java.util.List;
import java.util.Map;
import stockflow.shared.ApiException;
import stockflow.shared.Product;
import stockflow.shared.Transaction;
import stockflow.shared.TransactionStatus;
import stockflow.shared.TransactionType;

/**
 * Unit tests for M3 - TransactionStack, TransactionService (IN/OUT/Undo), and RevenueService.
 */
public class M3Test {
    private static final String TS = "2026-03-10T10:00:00";

    public static int runAll() {
        int passed = 0;
        testStackPushPopPeek(); passed++;
        testStockInAndStockOut(); passed++;
        testStockOutExceedsStockRejected(); passed++;
        testUndoInAndUndoOut(); passed++;
        testUndoEmptyStackAndDeletedProduct(); passed++;
        testRevenueSnapshotAndUndoExclusion(); passed++;
        return passed;
    }

    private static void testStackPushPopPeek() {
        TransactionStack stack = new TransactionStack();
        assertTrue(stack.isEmpty(), "new stack is empty");
        assertTrue(stack.peek() == null, "peek empty is null");
        assertTrue(stack.pop() == null, "pop empty is null");

        Transaction t1 = new Transaction("TXN-1", "A", "Item A", TransactionType.IN, 5, 10_000, 50_000, 0, 5, TS, "", TransactionStatus.ACTIVE);
        Transaction t2 = new Transaction("TXN-2", "A", "Item A", TransactionType.OUT, 2, 10_000, 20_000, 5, 3, TS, "", TransactionStatus.ACTIVE);
        stack.push(t1);
        stack.push(t2);
        assertEquals(2, stack.size(), "stack size 2");
        assertEquals("TXN-2", stack.peek().getId(), "LIFO peek returns TXN-2");
        assertEquals("TXN-2", stack.pop().getId(), "LIFO pop returns TXN-2");
        assertEquals("TXN-1", stack.pop().getId(), "LIFO pop returns TXN-1");
        assertTrue(stack.isEmpty(), "stack empty after popping all");
    }

    private static void testStockInAndStockOut() {
        Product p = new Product("P1", "Chuột", "Electronics", 200_000L, 10, 3, TS, TS);
        TransactionService svc = new TransactionService();

        Transaction inTx = svc.recordStockIn(p, 5, "Nhập thêm");
        assertEquals(15, p.getStock(), "stock increased to 15");
        assertEquals(10, inTx.getStockBefore(), "stockBefore = 10");
        assertEquals(15, inTx.getStockAfter(), "stockAfter = 15");

        Transaction outTx = svc.recordStockOut(p, 4, "Bán lẻ");
        assertEquals(11, p.getStock(), "stock decreased to 11");
        assertEquals(800_000L, outTx.getTotalAmount(), "totalAmount = 4 * 200k");
        assertEquals(2, svc.getUndoStack().size(), "2 transactions in stack");
    }

    private static void testStockOutExceedsStockRejected() {
        Product p = new Product("P2", "Tai nghe", "Electronics", 300_000L, 3, 2, TS, TS);
        TransactionService svc = new TransactionService();

        boolean rejected = false;
        try {
            svc.recordStockOut(p, 5, "Xuất vượt tồn");
        } catch (ApiException ex) {
            rejected = ex.getStatusCode() == 409;
        }
        assertTrue(rejected, "stock out > stock rejected with 409");
        assertEquals(3, p.getStock(), "stock unchanged after failed transaction");
        assertEquals(0, svc.getAllHistory().size(), "no transaction recorded on failure");
    }

    private static void testUndoInAndUndoOut() {
        Product p = new Product("P3", "Đèn LED", "Home", 150_000L, 10, 2, TS, TS);
        TransactionService svc = new TransactionService();

        svc.recordStockIn(p, 8, "Nhập");
        svc.recordStockOut(p, 3, "Xuất");
        assertEquals(15, p.getStock(), "stock 10 + 8 - 3 = 15");

        // Undo OUT (+3 -> 18)
        Transaction undoneOut = svc.undoLatest(p);
        assertEquals(TransactionStatus.UNDONE.name(), undoneOut.getStatus().name(), "OUT marked UNDONE");
        assertEquals(18, p.getStock(), "stock restored to 18 after undoing OUT");
        assertEquals(1, svc.getUndoStack().size(), "1 transaction remaining in stack");

        // Undo IN (-8 -> 10)
        Transaction undoneIn = svc.undoLatest(p);
        assertEquals(TransactionStatus.UNDONE.name(), undoneIn.getStatus().name(), "IN marked UNDONE");
        assertEquals(10, p.getStock(), "stock restored to 10 after undoing IN");
        assertEquals(0, svc.getUndoStack().size(), "stack now empty");
        assertEquals(2, svc.getAllHistory().size(), "audit trail preserved in history");
    }

    private static void testUndoEmptyStackAndDeletedProduct() {
        TransactionService svc = new TransactionService();
        boolean emptyRejected = false;
        try {
            svc.undoLatest(null);
        } catch (ApiException ex) {
            emptyRejected = ex.getStatusCode() == 409;
        }
        assertTrue(emptyRejected, "undo on empty stack rejected");

        Product p = new Product("P4", "Sản phẩm xóa", "Home", 100_000L, 5, 1, TS, TS);
        svc.recordStockIn(p, 5, "Nhập");
        boolean deletedRejected = false;
        try {
            svc.undoLatest(null);
        } catch (ApiException ex) {
            deletedRejected = ex.getStatusCode() == 409;
        }
        assertTrue(deletedRejected, "undo on deleted product rejected");
        assertEquals(1, svc.getUndoStack().size(), "stack not popped when undo fails");
    }

    private static void testRevenueSnapshotAndUndoExclusion() {
        Product p = new Product("P5", "Màn hình", "Electronics", 2_000_000L, 10, 2, TS, TS);
        TransactionService svc = new TransactionService();
        RevenueService rev = new RevenueService();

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
        if (!cond) throw new AssertionError("M3Test failed: " + msg);
    }

    private static void assertEquals(long expected, long actual, String msg) {
        if (expected != actual) throw new AssertionError("M3Test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    private static void assertEquals(String expected, String actual, String msg) {
        if (!expected.equals(actual)) throw new AssertionError("M3Test failed (" + msg + "): expected=" + expected + ", actual=" + actual);
    }

    public static void main(String[] args) {
        int count = runAll();
        System.out.println("PASS M3Test (" + count + " tests)");
    }
}
