package stockflow.shared;

import java.util.LinkedHashMap;
import java.util.Map;

public class transaction {
    private final String id;
    private final String sku;
    private final String productName;
    private final transaction_type type;
    private final int quantity;
    private final long unitPrice;
    private final long totalAmount;
    private final int stockBefore;
    private final int stockAfter;
    private final String createdAt;
    private final String note;
    private transaction_status status;

    public transaction(
            String id,
            String sku,
            String productName,
            transaction_type type,
            int quantity,
            long unitPrice,
            long totalAmount,
            int stockBefore,
            int stockAfter,
            String createdAt,
            String note,
            transaction_status status) {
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
        this.status = status == null ? transaction_status.ACTIVE : status;
    }

    public String getId() { return id; }
    public String getSku() { return sku; }
    public String getProductName() { return productName; }
    public transaction_type getType() { return type; }
    public int getQuantity() { return quantity; }
    public long getUnitPrice() { return unitPrice; }
    public long getTotalAmount() { return totalAmount; }
    public int getStockBefore() { return stockBefore; }
    public int getStockAfter() { return stockAfter; }
    public String getCreatedAt() { return createdAt; }
    public String getNote() { return note; }
    public transaction_status getStatus() { return status; }

    public void setStatus(transaction_status status) {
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
