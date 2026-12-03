package stockflow.members.m3;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import stockflow.shared.ApiException;
import stockflow.shared.Product;
import stockflow.shared.Transaction;
import stockflow.shared.TransactionStatus;
import stockflow.shared.TransactionType;

/**
 * Manages stock IN/OUT transactions, persistent history (ArrayList), and Undo via TransactionStack.
 * Member: M3 - Le Quang Huy (25110211)
 */
public class TransactionService {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final List<Transaction> history = new ArrayList<>();
    private final TransactionStack undoStack = new TransactionStack();
    private long nextSequence = 1;

    public TransactionStack getUndoStack() {
        return undoStack;
    }

    public List<Transaction> getAllHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Loads persisted transactions and rebuilds the Undo Stack with all ACTIVE transactions
     * in chronological order so Undo works seamlessly after restart.
     */
    public void loadHistory(List<Transaction> loaded) {
        history.clear();
        undoStack.clear();
        long maxSeq = 0;
        for (Transaction tx : loaded) {
            history.add(tx);
            if (tx.getStatus() == TransactionStatus.ACTIVE) {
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

    public Transaction recordStockIn(Product product, int quantity, String note) {
        if (product == null) {
            throw new ApiException(404, "Không tìm thấy sản phẩm để nhập kho.");
        }
        if (quantity <= 0) {
            throw new ApiException(400, "Số lượng nhập phải là số nguyên dương lớn hơn 0.");
        }
        int stockBefore = product.getStock();
        int stockAfter;
        long totalAmount;
        try {
            stockAfter = Math.addExact(stockBefore, quantity);
            totalAmount = Math.multiplyExact(product.getPrice(), (long) quantity);
        } catch (ArithmeticException ex) {
            throw new ApiException(400, "Số lượng hoặc tổng giá trị giao dịch bị tràn số.");
        }

        String now = LocalDateTime.now().format(ISO_FORMAT);
        product.setStock(stockAfter);
        product.setUpdatedAt(now);

        Transaction tx = new Transaction(
                String.format("TXN-%06d", nextSequence++),
                product.getSku(),
                product.getName(),
                TransactionType.IN,
                quantity,
                product.getPrice(),
                totalAmount,
                stockBefore,
                stockAfter,
                now,
                note == null ? "" : note.trim(),
                TransactionStatus.ACTIVE);
        history.add(tx);
        undoStack.push(tx);
        return tx;
    }

    public Transaction recordStockOut(Product product, int quantity, String note) {
        if (product == null) {
            throw new ApiException(404, "Không tìm thấy sản phẩm để xuất kho.");
        }
        if (quantity <= 0) {
            throw new ApiException(400, "Số lượng xuất phải là số nguyên dương lớn hơn 0.");
        }
        int stockBefore = product.getStock();
        if (quantity > stockBefore) {
            throw new ApiException(
                    409,
                    "Tồn kho không đủ để xuất (hiện có " + stockBefore + ", yêu cầu xuất " + quantity + ").");
        }
        int stockAfter = stockBefore - quantity;
        long totalAmount;
        try {
            totalAmount = Math.multiplyExact(product.getPrice(), (long) quantity);
        } catch (ArithmeticException ex) {
            throw new ApiException(400, "Tổng giá trị giao dịch bị tràn số.");
        }

        String now = LocalDateTime.now().format(ISO_FORMAT);
        product.setStock(stockAfter);
        product.setUpdatedAt(now);

        Transaction tx = new Transaction(
                String.format("TXN-%06d", nextSequence++),
                product.getSku(),
                product.getName(),
                TransactionType.OUT,
                quantity,
                product.getPrice(),
                totalAmount,
                stockBefore,
                stockAfter,
                now,
                note == null ? "" : note.trim(),
                TransactionStatus.ACTIVE);
        history.add(tx);
        undoStack.push(tx);
        return tx;
    }

    /**
     * Rolls back the last in-memory transaction if CSV persistence fails.
     */
    public void rollbackLastRecorded(Product product, Transaction tx) {
        if (!history.isEmpty() && history.get(history.size() - 1) == tx) {
            history.remove(history.size() - 1);
        }
        if (undoStack.peek() == tx) {
            undoStack.pop();
        }
        product.setStock(tx.getStockBefore());
    }

    /**
     * Validates and performs Undo on the top transaction of the stack.
     * Returns the undone transaction (status updated to UNDONE, kept in history for audit trail).
     * Never pops the stack if validation fails.
     */
    public Transaction undoLatest(Product targetProduct) {
        Transaction latest = undoStack.peek();
        if (latest == null) {
            throw new ApiException(409, "Stack hoàn tác đang rỗng, không có giao dịch nào để hoàn tác.");
        }
        if (latest.getStatus() == TransactionStatus.UNDONE) {
            throw new ApiException(409, "Giao dịch " + latest.getId() + " đã được hoàn tác trước đó.");
        }
        if (targetProduct == null) {
            throw new ApiException(
                    409,
                    "Không thể hoàn tác giao dịch " + latest.getId()
                            + " vì sản phẩm " + latest.getSku() + " đã bị xóa khỏi kho.");
        }

        int currentStock = targetProduct.getStock();
        int newStock;
        if (latest.getType() == TransactionType.IN) {
            if (currentStock < latest.getQuantity()) {
                throw new ApiException(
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
                throw new ApiException(409, "Hoàn tác xuất hàng gây tràn số tồn kho.");
            }
        }

        // All preconditions passed: mutate stock, mark UNDONE, and pop from Stack
        targetProduct.setStock(newStock);
        targetProduct.setUpdatedAt(LocalDateTime.now().format(ISO_FORMAT));
        latest.setStatus(TransactionStatus.UNDONE);
        undoStack.pop();
        return latest;
    }

    /**
     * Reverts an undo in memory if persisting to CSV fails.
     */
    public void rollbackUndo(Product targetProduct, Transaction undoneTx, int stockBeforeUndo) {
        targetProduct.setStock(stockBeforeUndo);
        undoneTx.setStatus(TransactionStatus.ACTIVE);
        undoStack.push(undoneTx);
    }

    /**
     * Returns filtered transaction history sorted newest-first.
     */
    public List<Transaction> queryHistory(String skuFilter, String typeFilter, String statusFilter, int limit) {
        String skuNorm = skuFilter == null ? "" : skuFilter.trim().toUpperCase();
        String typeNorm = (typeFilter == null || typeFilter.equalsIgnoreCase("all")) ? "" : typeFilter.trim().toUpperCase();
        String statusNorm = (statusFilter == null || statusFilter.equalsIgnoreCase("all")) ? "" : statusFilter.trim().toUpperCase();
        int maxItems = limit <= 0 ? history.size() : limit;

        List<Transaction> result = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0 && result.size() < maxItems; i--) {
            Transaction tx = history.get(i);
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
}
