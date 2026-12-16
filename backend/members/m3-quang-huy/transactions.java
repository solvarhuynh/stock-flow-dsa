package stockflow.members.m3;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import stockflow.shared.api_error;
import stockflow.shared.csv_utils;
import stockflow.shared.product;
import stockflow.shared.transaction;
import stockflow.shared.transaction_status;
import stockflow.shared.transaction_type;

// Nhập, xuất và Undo. Mỗi giao dịch hợp lệ được thêm vào lịch sử và đẩy lên Stack;
// Undo lấy đúng giao dịch mới nhất (LIFO) sau khi đã kiểm tra đủ điều kiện.
public class transactions {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private final List<transaction> history = new ArrayList<>();
    private final stack undoStack = new stack();
    private long nextSequence = 1;

    public stack getUndoStack() { return undoStack; }
    public List<transaction> getAllHistory() { return Collections.unmodifiableList(history); }

    // Khởi động lại: chỉ giao dịch ACTIVE được đưa lại vào Stack; mã tiếp theo = số lớn nhất + 1.
    public void loadHistory(List<transaction> loaded) {
        history.clear();
        undoStack.clear();
        long maxSeq = 0;
        for (transaction tx : loaded) {
            history.add(tx);
            if (tx.getStatus() == transaction_status.ACTIVE) {
                undoStack.push(tx);
            }
            maxSeq = Math.max(maxSeq, extractSequence(tx.getId()));
        }
        nextSequence = maxSeq + 1;
    }

    private long extractSequence(String txId) {
        if (txId == null) {
            return 0;
        }
        int dash = txId.lastIndexOf('-');
        if (dash < 0 || dash + 1 >= txId.length()) {
            return 0;
        }
        try {
            return Long.parseLong(txId.substring(dash + 1));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public transaction recordStockIn(product product, int quantity, String note) {
        if (product == null) {
            throw new api_error(404, "Không tìm thấy sản phẩm để nhập kho.");
        }
        requirePositiveQuantity(quantity, "nhập");
        int stockBefore = product.getStock();
        int stockAfter;
        long totalAmount;
        try {
            stockAfter = Math.addExact(stockBefore, quantity);
            totalAmount = Math.multiplyExact(product.getPrice(), (long) quantity);
        } catch (ArithmeticException ex) {
            throw new api_error(400, "Số lượng hoặc tổng giá trị giao dịch bị tràn số.");
        }
        return append(product, quantity, note, transaction_type.IN, stockBefore, stockAfter, totalAmount);
    }

    public transaction recordStockOut(product product, int quantity, String note) {
        if (product == null) {
            throw new api_error(404, "Không tìm thấy sản phẩm để xuất kho.");
        }
        requirePositiveQuantity(quantity, "xuất");
        int stockBefore = product.getStock();
        if (quantity > stockBefore) {
            throw new api_error(
                    409, "Tồn kho không đủ để xuất (hiện có " + stockBefore + ", yêu cầu xuất " + quantity + ").");
        }
        int stockAfter = stockBefore - quantity;
        long totalAmount;
        try {
            totalAmount = Math.multiplyExact(product.getPrice(), (long) quantity);
        } catch (ArithmeticException ex) {
            throw new api_error(400, "Tổng giá trị giao dịch bị tràn số.");
        }
        return append(product, quantity, note, transaction_type.OUT, stockBefore, stockAfter, totalAmount);
    }

    private static void requirePositiveQuantity(int quantity, String action) {
        if (quantity <= 0) {
            throw new api_error(400, "Số lượng " + action + " phải là số nguyên dương lớn hơn 0.");
        }
    }

    // Hoàn tác ghi CSV thất bại: trả tồn kho, bỏ giao dịch khỏi lịch sử và Stack.
    public void rollbackLastRecorded(product product, transaction tx) {
        if (!history.isEmpty() && history.get(history.size() - 1) == tx) {
            history.remove(history.size() - 1);
        }
        if (undoStack.peek() == tx) {
            undoStack.pop();
        }
        product.setStock(tx.getStockBefore());
    }

    // Chỉ thay đổi trạng thái sau khi mọi điều kiện đã hợp lệ; đánh dấu UNDONE rồi mới pop().
    public transaction undoLatest(product targetProduct) {
        transaction latest = undoStack.peek();
        if (latest == null) {
            throw new api_error(409, "Stack hoàn tác đang rỗng, không có giao dịch nào để hoàn tác.");
        }
        if (latest.getStatus() == transaction_status.UNDONE) {
            throw new api_error(409, "Giao dịch " + latest.getId() + " đã được hoàn tác trước đó.");
        }
        if (targetProduct == null) {
            throw new api_error(409, "Không thể hoàn tác giao dịch " + latest.getId()
                    + " vì sản phẩm " + latest.getSku() + " đã bị xóa khỏi kho.");
        }
        int currentStock = targetProduct.getStock();
        int newStock;
        if (latest.getType() == transaction_type.IN) {
            if (currentStock < latest.getQuantity()) {
                throw new api_error(409, "Không thể hoàn tác nhập hàng " + latest.getId()
                        + " vì tồn kho hiện tại (" + currentStock
                        + ") nhỏ hơn số lượng đã nhập (" + latest.getQuantity() + ").");
            }
            newStock = currentStock - latest.getQuantity();
        } else {
            try {
                newStock = Math.addExact(currentStock, latest.getQuantity());
            } catch (ArithmeticException ex) {
                throw new api_error(409, "Hoàn tác xuất hàng gây tràn số tồn kho.");
            }
        }
        targetProduct.setStock(newStock);
        targetProduct.setUpdatedAt(LocalDateTime.now().format(ISO_FORMAT));
        latest.setStatus(transaction_status.UNDONE);
        undoStack.pop();
        return latest;
    }

    // Hoàn tác thao tác Undo khi lưu CSV thất bại (giao dịch ACTIVE trở lại đỉnh Stack).
    public void rollbackUndo(product targetProduct, transaction undoneTx, int stockBeforeUndo) {
        targetProduct.setStock(stockBeforeUndo);
        undoneTx.setStatus(transaction_status.ACTIVE);
        undoStack.push(undoneTx);
    }

    // Lọc lịch sử từ mới nhất về cũ; limit <= 0 nghĩa là lấy toàn bộ.
    public List<transaction> queryHistory(String skuFilter, String typeFilter, String statusFilter, int limit) {
        String skuNorm = skuFilter == null ? "" : skuFilter.trim().toUpperCase();
        String typeNorm = (typeFilter == null || typeFilter.equalsIgnoreCase("all")) ? "" : typeFilter.trim().toUpperCase();
        String statusNorm = (statusFilter == null || statusFilter.equalsIgnoreCase("all")) ? "" : statusFilter.trim().toUpperCase();
        int maxItems = limit <= 0 ? history.size() : limit;
        List<transaction> result = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0 && result.size() < maxItems; i--) {
            transaction tx = history.get(i);
            if (!skuNorm.isEmpty() && !tx.getSku().toUpperCase().contains(skuNorm)) continue;
            if (!typeNorm.isEmpty() && !tx.getType().name().equals(typeNorm)) continue;
            if (!statusNorm.isEmpty() && !tx.getStatus().name().equals(statusNorm)) continue;
            result.add(tx);
        }
        return result;
    }

    private transaction append(product item, int quantity, String note, transaction_type type,
                               int before, int after, long total) {
        String now = LocalDateTime.now().format(ISO_FORMAT);
        item.setStock(after);
        item.setUpdatedAt(now);
        transaction tx = new transaction(String.format("TXN-%06d", nextSequence++),
                item.getSku(), item.getName(), type, quantity, item.getPrice(), total,
                before, after, now, note == null ? "" : note.trim(), transaction_status.ACTIVE);
        history.add(tx);
        undoStack.push(tx);
        return tx;
    }

    // Đọc/ghi CSV của module; thuật toán nghiệp vụ ở phía trên.
    public static class csv {
        private static final List<String> HEADERS = List.of(
                "id", "sku", "productName", "type", "quantity", "unitPrice",
                "totalAmount", "stockBefore", "stockAfter", "createdAt", "note", "status");

        public List<transaction> load(Path csvPath) throws IOException {
            List<List<String>> rows = csv_utils.readAll(csvPath);
            List<transaction> list = new ArrayList<>();
            for (int i = 1; i < rows.size(); i++) {
                List<String> r = rows.get(i);
                if (r.size() < 12) continue;
                String id = r.get(0).trim();
                String sku = r.get(1).trim();
                int quantity = Integer.parseInt(r.get(4).trim());
                if (id.isEmpty() || sku.isEmpty() || quantity <= 0) continue;
                list.add(new transaction(
                        id, sku, r.get(2).trim(), transaction_type.parse(r.get(3)), quantity,
                        Long.parseLong(r.get(5).trim()), Long.parseLong(r.get(6).trim()),
                        Integer.parseInt(r.get(7).trim()), Integer.parseInt(r.get(8).trim()),
                        r.get(9).trim(), r.get(10), transaction_status.parse(r.get(11))));
            }
            return list;
        }

        public void save(Path csvPath, List<transaction> transactions) throws IOException {
            List<List<String>> rows = new ArrayList<>(transactions.size());
            for (transaction t : transactions) {
                rows.add(List.of(
                        t.getId(),
                        t.getSku(),
                        t.getProductName(),
                        t.getType().name(),
                        String.valueOf(t.getQuantity()),
                        String.valueOf(t.getUnitPrice()),
                        String.valueOf(t.getTotalAmount()),
                        String.valueOf(t.getStockBefore()),
                        String.valueOf(t.getStockAfter()),
                        t.getCreatedAt(),
                        t.getNote(),
                        t.getStatus().name()));
            }
            csv_utils.writeAllAtomically(csvPath, HEADERS, rows);
        }
    }
}
