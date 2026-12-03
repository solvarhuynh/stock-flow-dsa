package stockflow.shared;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared Transaction domain model (designed by M3 - Le Quang Huy).
 * Stores snapshots of product name and unit price at transaction time
 * so revenue reports remain accurate even if product details change later.
 */
public class Transaction {
    private final String id;
    private final String sku;
    private final String productName;
    private final TransactionType type;
    private final int quantity;
    private final long unitPrice;
    private final long totalAmount;
    private final int stockBefore;
    private final int stockAfter;
    private final String createdAt;
    private final String note;
    private TransactionStatus status;

    public Transaction(
            String id,
            String sku,
            String productName,
            TransactionType type,
            int quantity,
            long unitPrice,
            long totalAmount,
            int stockBefore,
            int stockAfter,
            String createdAt,
            String note,
            TransactionStatus status) {
        this.id = id;
        this.sku = sku;
        this.productName = productName;
        this.type = type;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalAmount = totalAmount;
        this.stockBefore = stockBefore;
        this.stockAfter = stockAfter;
        this.createdAt = createdAt;
        this.note = note == null ? "" : note;
        this.status = status == null ? TransactionStatus.ACTIVE : status;
    }

    public String getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public TransactionType getType() {
        return type;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getUnitPrice() {
        return unitPrice;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public int getStockBefore() {
        return stockBefore;
    }

    public int getStockAfter() {
        return stockAfter;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getNote() {
        return note;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("sku", sku);
        map.put("productName", productName);
        map.put("type", type.name());
        map.put("quantity", quantity);
        map.put("unitPrice", unitPrice);
        map.put("totalAmount", totalAmount);
        map.put("stockBefore", stockBefore);
        map.put("stockAfter", stockAfter);
        map.put("createdAt", createdAt);
        map.put("note", note);
        map.put("status", status.name());
        return map;
    }
}
