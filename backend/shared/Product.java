package stockflow.shared;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared Product domain model (designed by M1 - Huynh Trung Nghia).
 * Price is stored in VND as a 64-bit long to avoid floating-point rounding errors.
 */
public class Product {
    private final String sku;
    private String name;
    private String category;
    private long price;
    private int stock;
    private int reorderLevel;
    private final String createdAt;
    private String updatedAt;

    public Product(
            String sku,
            String name,
            String category,
            long price,
            int stock,
            int reorderLevel,
            String createdAt,
            String updatedAt) {
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
        this.reorderLevel = reorderLevel;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Product copy() {
        return new Product(sku, name, category, price, stock, reorderLevel, createdAt, updatedAt);
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public long getPrice() {
        return price;
    }

    public void setPrice(long price) {
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public StockStatus getStatus() {
        return StockStatus.fromStock(stock, reorderLevel);
    }

    public long getInventoryValue() {
        return Math.multiplyExact(price, (long) stock);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("sku", sku);
        map.put("name", name);
        map.put("category", category);
        map.put("price", price);
        map.put("stock", stock);
        map.put("reorderLevel", reorderLevel);
        map.put("status", getStatus().getCode());
        map.put("createdAt", createdAt);
        map.put("updatedAt", updatedAt);
        return map;
    }
}
