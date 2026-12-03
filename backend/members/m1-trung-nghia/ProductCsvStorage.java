package stockflow.members.m1;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import stockflow.shared.CsvUtils;
import stockflow.shared.Product;

/**
 * CSV persistence for Product records (UTF-8, RFC-4180, atomic writes).
 * Member: M1 - Huynh Trung Nghia (24133903)
 */
public class ProductCsvStorage {
    private static final List<String> HEADERS = List.of(
            "sku", "name", "category", "price", "stock", "reorderLevel", "createdAt", "updatedAt");

    public List<Product> load(Path csvPath) throws IOException {
        List<List<String>> rows = CsvUtils.readAll(csvPath);
        List<Product> products = new ArrayList<>();
        if (rows.size() <= 1) {
            return products;
        }
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.size() < 8) {
                continue;
            }
            String sku = row.get(0).trim();
            String name = row.get(1).trim();
            String category = row.get(2).trim();
            long price = Long.parseLong(row.get(3).trim());
            int stock = Integer.parseInt(row.get(4).trim());
            int reorderLevel = Integer.parseInt(row.get(5).trim());
            String createdAt = row.get(6).trim();
            String updatedAt = row.get(7).trim();
            if (!sku.isEmpty() && !name.isEmpty() && price >= 0 && stock >= 0 && reorderLevel >= 0) {
                products.add(new Product(sku, name, category, price, stock, reorderLevel, createdAt, updatedAt));
            }
        }
        return products;
    }

    public void save(Path csvPath, List<Product> products) throws IOException {
        List<List<String>> rows = new ArrayList<>(products.size());
        for (Product p : products) {
            rows.add(List.of(
                    p.getSku(),
                    p.getName(),
                    p.getCategory(),
                    String.valueOf(p.getPrice()),
                    String.valueOf(p.getStock()),
                    String.valueOf(p.getReorderLevel()),
                    p.getCreatedAt(),
                    p.getUpdatedAt()));
        }
        CsvUtils.writeAllAtomically(csvPath, HEADERS, rows);
    }
}
