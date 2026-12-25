package stockflow.members.m3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.api_error;
import stockflow.shared.json;
import stockflow.shared.product;
import stockflow.shared.transaction;

public class demo {
    public static Map<String, Object> runDemo(Map<String, Object> input) {
        int inQty = json.optionalInt(input, "inQuantity", 15);
        int outQty = json.optionalInt(input, "outQuantity", 6);
        boolean performUndo = json.optionalBoolean(input, "undo", true);
        String ts = "2026-03-10T09:00:00";
        product product = new product("STK-DEMO-01", "Bàn phím cơ Demo", "Điện tử", 950_000L, 20, 5, ts, ts);
        transactions txService = new transactions();
        revenue revenueService = new revenue();
        Map<String, Object> initialProduct = product.toMap();
        transaction t1 = txService.recordStockIn(product, inQty, "Demo nhập hàng");
        Map<String, Object> stackAfterIn = txService.getUndoStack().getSnapshot(10);
        transaction t2 = txService.recordStockOut(product, outQty, "Demo xuất bán");
        // Capture each stage now: Undo mutates the same transaction object later.
        Map<String, Object> recordedOutBeforeUndo = t2.toMap();
        Map<String, Object> stackBeforeUndo = txService.getUndoStack().getSnapshot(10);
        Map<String, Object> revenueBeforeUndo = revenueService.buildSummary(txService.getAllHistory(), List.of(product));
        int stockBeforeRejection = product.getStock();
        int historyBeforeRejection = txService.getAllHistory().size();
        int stackBeforeRejection = txService.getUndoStack().size();
        int rejectedQuantity = Math.addExact(stockBeforeRejection, 1);
        Map<String, Object> rejectedStockOut = new LinkedHashMap<>();
        try {
            txService.recordStockOut(product, rejectedQuantity, "Thử xuất vượt tồn");
            throw new IllegalStateException("Demo lỗi: xuất vượt tồn đã được chấp nhận.");
        } catch (api_error ex) {
            if (ex.getStatusCode() != 409) throw ex;
            rejectedStockOut.put("statusCode", ex.getStatusCode());
            rejectedStockOut.put("message", ex.getMessage());
        }
        rejectedStockOut.put("requestedQuantity", rejectedQuantity);
        rejectedStockOut.put("stockBefore", stockBeforeRejection);
        rejectedStockOut.put("stockAfter", product.getStock());
        rejectedStockOut.put("historyBefore", historyBeforeRejection);
        rejectedStockOut.put("historyAfter", txService.getAllHistory().size());
        rejectedStockOut.put("stackBefore", stackBeforeRejection);
        rejectedStockOut.put("stackAfter", txService.getUndoStack().size());
        transaction undone = null;
        if (performUndo) {
            undone = txService.undoLatest(product);
        }
        Map<String, Object> revenueAfterUndo = revenueService.buildSummary(txService.getAllHistory(), List.of(product));
        List<Map<String, Object>> historyList = new ArrayList<>();
        for (transaction tx : txService.getAllHistory()) {
            historyList.add(tx.toMap());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M3 - Lê Quang Huy (25110211)");
        result.put("structure", "stack (Custom LIFO Linked Stack) + revenue");
        result.put("initialProduct", initialProduct);
        result.put("stackAfterIn", stackAfterIn);
        result.put("recordedOutBeforeUndo", recordedOutBeforeUndo);
        result.put("stackBeforeUndo", stackBeforeUndo);
        result.put("rejectedStockOut", rejectedStockOut);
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
        stockflow.app.console.print("m3", runDemo(Map.of()));
    }
}
