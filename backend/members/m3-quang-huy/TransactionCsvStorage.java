package stockflow.members.m3;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import stockflow.shared.CsvUtils;
import stockflow.shared.Transaction;
import stockflow.shared.TransactionStatus;
import stockflow.shared.TransactionType;

/**
 * CSV persistence for Transaction history (UTF-8, RFC-4180, atomic writes).
 * Member: M3 - Le Quang Huy (25110211)
 */
public class TransactionCsvStorage {
    private static final List<String> HEADERS = List.of(
            "id", "sku", "productName", "type", "quantity", "unitPrice",
            "totalAmount", "stockBefore", "stockAfter", "createdAt", "note", "status");

    public List<Transaction> load(Path csvPath) throws IOException {
        List<List<String>> rows = CsvUtils.readAll(csvPath);
        List<Transaction> list = new ArrayList<>();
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
            TransactionType type = TransactionType.parse(r.get(3));
            int quantity = Integer.parseInt(r.get(4).trim());
            long unitPrice = Long.parseLong(r.get(5).trim());
            long totalAmount = Long.parseLong(r.get(6).trim());
            int stockBefore = Integer.parseInt(r.get(7).trim());
            int stockAfter = Integer.parseInt(r.get(8).trim());
            String createdAt = r.get(9).trim();
            String note = r.get(10);
            TransactionStatus status = TransactionStatus.parse(r.get(11));
            if (!id.isEmpty() && !sku.isEmpty() && quantity > 0) {
                list.add(new Transaction(
                        id, sku, productName, type, quantity, unitPrice,
                        totalAmount, stockBefore, stockAfter, createdAt, note, status));
            }
        }
        return list;
    }

    public void save(Path csvPath, List<Transaction> transactions) throws IOException {
        List<List<String>> rows = new ArrayList<>(transactions.size());
        for (Transaction t : transactions) {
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
        CsvUtils.writeAllAtomically(csvPath, HEADERS, rows);
    }
}
