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

// Nhập, xuất và Undo; chỉ ghi nhận khi các điều kiện nghiệp vụ đã hợp lệ.
public class transactions {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private final List<transaction> history = new ArrayList<>();
    private final stack undoStack = new stack();
    private long nextSequence = 1;

    public stack getUndoStack() { return undoStack; }
    public List<transaction> getAllHistory() { return Collections.unmodifiableList(history); }

    public void loadHistory(List<transaction> loaded) {
        history.clear();
        undoStack.clear();
        long maxSeq = 0;
        for (transaction tx : loaded) {
            history.add(tx);
            if (tx.getStatus() == transaction_status.ACTIVE) {
                undoStack.push(tx);
            }
            long seq = extractSequence(tx.getId());
            if (seq > maxSeq) {
                maxSeq = seq;
            }
        }
        nextSequence = maxSeq + 1;
    }

    private long extractSequence(String txId) {
        if (txId == null) {
            return 0;
        }
        int dash = txId.lastIndexOf('-');
        if (dash >= 0 && dash + 1 < txId.length()) {
            try {
                return Long.parseLong(txId.substring(dash + 1));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    public transaction recordStockIn(product product, int quantity, String note) {
        if (product == null) {
            throw new api_error(404, "Không tìm thấy sản phẩm để nhập kho.");
        }
        if (quantity <= 0) {
            throw new api_error(400, "Số lượng nhập phải là số nguyên dương lớn hơn 0.");
        }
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
        if (quantity <= 0) {
            throw new api_error(400, "Số lượng xuất phải là số nguyên dương lớn hơn 0.");
        }
        int stockBefore = product.getStock();
        if (quantity > stockBefore) {
            throw new api_error(
                    409,
                    "Tồn kho không đủ để xuất (hiện có " + stockBefore + ", yêu cầu xuất " + quantity + ").");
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

    public void rollbackLastRecorded(product product, transaction tx) {
        if (!history.isEmpty() && history.get(history.size() - 1) == tx) {
            history.remove(history.size() - 1);
        }
        if (undoStack.peek() == tx) {
            undoStack.pop();
        }
        product.setStock(tx.getStockBefore());
    }

    public transaction undoLatest(product targetProduct) {
        transaction latest = undoStack.peek();
        if (latest == null) {
            throw new api_error(409, "Stack hoàn tác đang rỗng, không có giao dịch nào để hoàn tác.");
        }
        if (latest.getStatus() == transaction_status.UNDONE) {
            throw new api_error(409, "Giao dịch " + latest.getId() + " đã được hoàn tác trước đó.");
        }
        if (targetProduct == null) {
            throw new api_error(
                    409,
                    "Không thể hoàn tác giao dịch " + latest.getId()
                            + " vì sản phẩm " + latest.getSku() + " đã bị xóa khỏi kho.");
        }

        int currentStock = targetProduct.getStock();
        int newStock;
        if (latest.getType() == transaction_type.IN) {
            if (currentStock < latest.getQuantity()) {
                throw new api_error(
                        409,
                        "Không thể hoàn tác nhập hàng " + latest.getId()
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

        // All preconditions passed: mutate stock, mark UNDONE, and pop from Stack
        targetProduct.setStock(newStock);
        targetProduct.setUpdatedAt(LocalDateTime.now().format(ISO_FORMAT));
        latest.setStatus(transaction_status.UNDONE);
        undoStack.pop();
        return latest;
    }

    public void rollbackUndo(product targetProduct, transaction undoneTx, int stockBeforeUndo) {
        targetProduct.setStock(stockBeforeUndo);
        undoneTx.setStatus(transaction_status.ACTIVE);
        undoStack.push(undoneTx);
    }

    public List<transaction> queryHistory(String skuFilter, String typeFilter, String statusFilter, int limit) {
        String skuNorm = skuFilter == null ? "" : skuFilter.trim().toUpperCase();
        String typeNorm = (typeFilter == null || typeFilter.equalsIgnoreCase("all")) ? "" : typeFilter.trim().toUpperCase();
        String statusNorm = (statusFilter == null || statusFilter.equalsIgnoreCase("all")) ? "" : statusFilter.trim().toUpperCase();
        int maxItems = limit <= 0 ? history.size() : limit;
        List<transaction> result = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0 && result.size() < maxItems; i--) {
            transaction tx = history.get(i);
            if (!skuNorm.isEmpty() && !tx.getSku().toUpperCase().contains(skuNorm)) {
                continue;
            }
            if (!typeNorm.isEmpty() && !tx.getType().name().equals(typeNorm)) {
                continue;
            }
            if (!statusNorm.isEmpty() && !tx.getStatus().name().equals(statusNorm)) {
                continue;
            }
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
            if (rows.size() <= 1) {
                return list;
            }
            for (int i = 1; i < rows.size(); i++) {
                List<String> r = rows.get(i);
                if (r.size() < 12) {
                    continue;
                }
                String id = r.get(0).trim();
                String sku = r.get(1).trim();
                String productName = r.get(2).trim();
                transaction_type type = transaction_type.parse(r.get(3));
                int quantity = Integer.parseInt(r.get(4).trim());
                long unitPrice = Long.parseLong(r.get(5).trim());
                long totalAmount = Long.parseLong(r.get(6).trim());
                int stockBefore = Integer.parseInt(r.get(7).trim());
                int stockAfter = Integer.parseInt(r.get(8).trim());
                String createdAt = r.get(9).trim();
                String note = r.get(10);
                transaction_status status = transaction_status.parse(r.get(11));
                if (!id.isEmpty() && !sku.isEmpty() && quantity > 0) {
                    list.add(new transaction(
                            id, sku, productName, type, quantity, unitPrice,
                            totalAmount, stockBefore, stockAfter, createdAt, note, status));
                }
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
