package stockflow.members.m3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.JsonUtils;
import stockflow.shared.Product;
import stockflow.shared.Transaction;

/**
 * Standalone and API demo for M3 - Le Quang Huy (Transactions, Stack Undo & Revenue).
 */
public class M3Demo {
    public static Map<String, Object> runDemo(Map<String, Object> input) {
        int inQty = JsonUtils.optionalInt(input, "inQuantity", 15);
        int outQty = JsonUtils.optionalInt(input, "outQuantity", 6);
        boolean performUndo = JsonUtils.optionalBoolean(input, "undo", true);

        String ts = "2026-03-10T09:00:00";
        Product product = new Product("STK-DEMO-01", "Bàn phím cơ Demo", "Electronics", 950_000L, 20, 5, ts, ts);
        TransactionService txService = new TransactionService();
        RevenueService revenueService = new RevenueService();

        Transaction t1 = txService.recordStockIn(product, inQty, "Demo nhập hàng");
        Transaction t2 = txService.recordStockOut(product, outQty, "Demo xuất bán");
        Map<String, Object> revenueBeforeUndo = revenueService.buildSummary(txService.getAllHistory(), List.of(product));

        Transaction undone = null;
        if (performUndo) {
            undone = txService.undoLatest(product);
        }
        Map<String, Object> revenueAfterUndo = revenueService.buildSummary(txService.getAllHistory(), List.of(product));

        List<Map<String, Object>> historyList = new ArrayList<>();
        for (Transaction tx : txService.getAllHistory()) {
            historyList.add(tx.toMap());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M3 - Lê Quang Huy (25110211)");
        result.put("structure", "TransactionStack (Custom LIFO Linked Stack) + RevenueService");
        result.put("finalProduct", product.toMap());
        result.put("recordedIn", t1.toMap());
        result.put("recordedOut", t2.toMap());
        result.put("undoneTransaction", undone == null ? null : undone.toMap());
        result.put("revenueBeforeUndo", revenueBeforeUndo);
        result.put("revenueAfterUndo", revenueAfterUndo);
        result.put("stackSnapshot", txService.getUndoStack().getSnapshot(10));
        result.put("history", historyList);
        return result;
    }

    public static void main(String[] args) {
        System.out.println(JsonUtils.stringify(runDemo(Map.of())));
    }
}
