package stockflow.app;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import stockflow.members.m1.products;
import stockflow.shared.api_error;
import stockflow.shared.json;
import stockflow.shared.product;
import stockflow.shared.transaction;

// Phân công: M1 giữ CRUD; M3 giữ nhập/xuất/Undo, M4 phối hợp cập nhật Heap.
// Ghi đồng bộ các chỉ mục và CSV, khôi phục bộ nhớ nếu lưu thất bại.
public class actions {
    private final inventory s;

    actions(inventory s) { this.s = s; }

    Map<String, Object> createProduct(Map<String, Object> payload) {
        String sku = json.requireString(payload, "sku");
        String name = json.requireString(payload, "name");
        String category = json.requireString(payload, "category");
        long price = json.requireLong(payload, "price");
        int stock = json.requireInt(payload, "stock");
        int reorderLevel = json.optionalInt(payload, "reorderLevel", 10);

        // 1. Validate
        product product = s.productService.validateAndBuildNew(sku, name, category, price, stock, reorderLevel);
        for (transaction tx : s.transactionService.getAllHistory()) {
            if (tx.getSku().equals(product.getSku())) {
                throw new api_error(409, "SKU đã có lịch sử giao dịch. Hãy dùng mã mới để tránh nhầm sản phẩm khi hoàn tác.");
            }
        }
        // 2. Hash Table
        s.hashTable.put(product);
        // 3. AVL Tree
        s.priceAvl.insert(product);
        // 4. Min Heap
        s.stockMinHeap.insert(product);
        // 5. Persist (rollback on I/O failure)
        try {
            s.inventory_csv.persistProductsOnly();
        } catch (IOException ioEx) {
            s.hashTable.remove(product.getSku());
            s.priceAvl.delete(product.getPrice(), product.getSku());
            s.stockMinHeap.remove(product.getSku());
            throw new api_error(500, "Lưu sản phẩm thất bại: " + ioEx.getMessage());
        }
        s.inventory_csv.addLog("success", "M1/product", "Thêm sản phẩm " + product.getSku() + " (" + product.getName() + ").");
        return product.toMap();
    }

    Map<String, Object> updateProduct(Map<String, Object> payload) {
        String sku = json.requireString(payload, "sku");
        product product = s.productService.requireBySku(sku);
        String newName = json.optionalString(payload, "name", product.getName());
        String newCategory = json.optionalString(payload, "category", product.getCategory());
        long newPrice = json.optionalLong(payload, "price", product.getPrice());
        int newReorder = json.optionalInt(payload, "reorderLevel", product.getReorderLevel());
        s.productService.validateUpdateFields(newName, newCategory, newPrice, newReorder);
        String oldName = product.getName();
        String oldCategory = product.getCategory();
        long oldPrice = product.getPrice();
        int oldReorder = product.getReorderLevel();
        String oldUpdated = product.getUpdatedAt();

        // Must remove old (oldPrice, sku) from AVL BEFORE mutating price
        boolean priceChanged = newPrice != oldPrice;
        if (priceChanged) {
            s.priceAvl.delete(oldPrice, product.getSku());
        }
        product.setName(newName);
        product.setCategory(newCategory);
        product.setPrice(newPrice);
        product.setReorderLevel(newReorder);
        product.setUpdatedAt(products.nowIso());
        if (priceChanged) {
            s.priceAvl.insert(product);
        }

        try {
            s.inventory_csv.persistProductsOnly();
        } catch (IOException ioEx) {
            if (priceChanged) {
                s.priceAvl.delete(newPrice, product.getSku());
            }
            product.setName(oldName);
            product.setCategory(oldCategory);
            product.setPrice(oldPrice);
            product.setReorderLevel(oldReorder);
            product.setUpdatedAt(oldUpdated);
            if (priceChanged) {
                s.priceAvl.insert(product);
            }
            throw new api_error(500, "Cập nhật sản phẩm thất bại: " + ioEx.getMessage());
        }
        s.inventory_csv.addLog("info", "M1/M2", "Cập nhật sản phẩm " + product.getSku()
                + (priceChanged ? " (giá: " + oldPrice + " -> " + newPrice + ")" : "."));
        return product.toMap();
    }

    Map<String, Object> deleteProduct(Map<String, Object> payload) {
        String sku = json.requireString(payload, "sku");
        product existing = s.productService.requireBySku(sku);

        // Remove from all active indices (keep historical transactions intact for audit)
        s.hashTable.remove(existing.getSku());
        s.priceAvl.delete(existing.getPrice(), existing.getSku());
        s.stockMinHeap.remove(existing.getSku());

        try {
            s.inventory_csv.persistProductsOnly();
        } catch (IOException ioEx) {
            s.hashTable.put(existing);
            s.priceAvl.insert(existing);
            s.stockMinHeap.insert(existing);
            throw new api_error(500, "Xóa sản phẩm thất bại: " + ioEx.getMessage());
        }
        s.inventory_csv.addLog("warning", "M1/product", "Đã xóa sản phẩm " + existing.getSku() + " (giữ nguyên lịch sử giao dịch).");
        return Map.of("deleted", true, "sku", existing.getSku());
    }

    Map<String, Object> stockIn(Map<String, Object> payload) { return recordStock(payload, true); }
    Map<String, Object> stockOut(Map<String, Object> payload) { return recordStock(payload, false); }

    Map<String, Object> recordStock(Map<String, Object> payload, boolean incoming) {
        String sku = json.requireString(payload, "sku");
        int quantity = json.requireInt(payload, "quantity");
        String note = json.optionalString(payload, "note", "");
        product product = s.productService.requireBySku(sku);
        transaction tx = incoming ? s.transactionService.recordStockIn(product, quantity, note)
                : s.transactionService.recordStockOut(product, quantity, note);
        s.stockMinHeap.update(product);

        try {
            s.inventory_csv.persistAll();
        } catch (IOException ioEx) {
            s.transactionService.rollbackLastRecorded(product, tx);
            s.stockMinHeap.update(product);
            throw new api_error(500, "Lưu giao dịch " + (incoming ? "nhập" : "xuất") + " kho thất bại: " + ioEx.getMessage());
        }

        s.inventory_csv.addLog(incoming ? "success" : "info", incoming ? "M3/StockIn" : "M3/StockOut",
                (incoming ? "Nhập +" : "Xuất -") + quantity + " " + product.getSku()
                + " (tồn: " + tx.getStockBefore() + " -> " + tx.getStockAfter() + ").");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("product", product.toMap());
        res.put("transaction", tx.toMap());
        res.put("undoStackSize", s.transactionService.getUndoStack().size());
        return res;
    }

    Map<String, Object> undoLatestTransaction() { return undoLatestTransaction(Map.of()); }

    Map<String, Object> undoLatestTransaction(Map<String, Object> payload) {
        transaction peeked = s.transactionService.getUndoStack().peek();
        String expectedId = json.optionalString(payload, "expectedId", "");
        if (!expectedId.isEmpty() && (peeked == null || !expectedId.equals(peeked.getId()))) {
            throw new api_error(409, "Đỉnh Stack đã thay đổi. Hãy tải lại lịch sử và xác nhận giao dịch mới nhất.");
        }
        if (peeked == null) {
            throw new api_error(409, "Không còn giao dịch nào trong Stack để hoàn tác.");
        }
        product target = s.hashTable.get(peeked.getSku());
        int stockBeforeUndo = target == null ? 0 : target.getStock();
        transaction undone = s.transactionService.undoLatest(target);
        s.stockMinHeap.update(target);

        try {
            s.inventory_csv.persistAll();
        } catch (IOException ioEx) {
            s.transactionService.rollbackUndo(target, undone, stockBeforeUndo);
            s.stockMinHeap.update(target);
            throw new api_error(500, "Lưu trạng thái hoàn tác thất bại: " + ioEx.getMessage());
        }

        s.inventory_csv.addLog("warning", "M3/Undo", "Đã hoàn tác " + undone.getId()
                + " (" + undone.getType() + " " + undone.getQuantity() + " " + undone.getSku() + ").");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("undoneTransaction", undone.toMap());
        res.put("product", target.toMap());
        res.put("undoStackSize", s.transactionService.getUndoStack().size());
        return res;
    }
}
