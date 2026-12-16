package stockflow.members.m1;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import stockflow.shared.api_error;
import stockflow.shared.csv_utils;
import stockflow.shared.product;

public class products {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private final hash hashTable;

    public products(hash hashTable) {
        this.hashTable = hashTable;
    }

    public hash getHashTable() { return hashTable; }
    public static String nowIso() { return LocalDateTime.now().format(ISO_FORMAT); }

    public product validateAndBuildNew(
            String rawSku, String rawName, String rawCategory, long price, int stock, int reorderLevel) {
        String sku = rawSku == null ? "" : rawSku.trim().toUpperCase();
        String name = rawName == null ? "" : rawName.trim();
        String category = rawCategory == null ? "" : rawCategory.trim();

        if (sku.isEmpty()) {
            throw new api_error(400, "Mã SKU không được để trống.");
        }
        if (sku.length() > 64) {
            throw new api_error(400, "Mã SKU tối đa 64 ký tự.");
        }
        if (name.isEmpty()) {
            throw new api_error(400, "Tên sản phẩm không được để trống.");
        }
        if (category.isEmpty()) {
            throw new api_error(400, "Danh mục sản phẩm không được để trống.");
        }
        if (price < 0) {
            throw new api_error(400, "Giá sản phẩm không được âm.");
        }
        if (stock < 0) {
            throw new api_error(400, "Tồn kho ban đầu không được âm.");
        }
        if (reorderLevel < 0) {
            throw new api_error(400, "Ngưỡng cảnh báo tồn kho không được âm.");
        }
        if (hashTable.containsKey(sku)) {
            throw new api_error(409, "Mã SKU '" + sku + "' đã tồn tại trong hệ thống.");
        }
        String now = nowIso();
        return new product(sku, name, category, price, stock, reorderLevel, now, now);
    }

    public void validateUpdateFields(String name, String category, long price, int reorderLevel) {
        if (name == null || name.trim().isEmpty()) {
            throw new api_error(400, "Tên sản phẩm không được để trống.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new api_error(400, "Danh mục sản phẩm không được để trống.");
        }
        if (price < 0) {
            throw new api_error(400, "Giá sản phẩm không được âm.");
        }
        if (reorderLevel < 0) {
            throw new api_error(400, "Ngưỡng cảnh báo tồn kho không được âm.");
        }
    }

    public product requireBySku(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            throw new api_error(400, "Mã SKU không được để trống.");
        }
        product found = hashTable.get(sku);
        if (found == null) {
            throw new api_error(404, "Không tìm thấy sản phẩm với mã SKU: " + sku.trim());
        }
        return found;
    }

    public hash_view.LookupResult lookupWithTrace(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            throw new api_error(400, "Mã SKU không được để trống.");
        }
        return hashTable.getWithTrace(sku);
    }

    public List<product> listProducts(String category, String status, String keyword) {
        String catFilter = (category == null || category.equalsIgnoreCase("all")) ? "" : category.trim().toLowerCase();
        String statusFilter = (status == null || status.equalsIgnoreCase("all")) ? "" : status.trim().toLowerCase();
        String kwFilter = keyword == null ? "" : keyword.trim().toLowerCase();
        List<product> result = new ArrayList<>();
        for (product p : hashTable.values()) {
            if (!catFilter.isEmpty() && !p.getCategory().toLowerCase().equals(catFilter)) {
                continue;
            }
            if (!statusFilter.isEmpty() && !p.getStatus().getCode().equals(statusFilter)) {
                continue;
            }
            if (!kwFilter.isEmpty()) {
                boolean matchSku = p.getSku().toLowerCase().contains(kwFilter);
                boolean matchName = p.getName().toLowerCase().contains(kwFilter);
                boolean matchCat = p.getCategory().toLowerCase().contains(kwFilter);
                if (!matchSku && !matchName && !matchCat) {
                    continue;
                }
            }
            result.add(p);
        }
        result.sort(Comparator.comparing(product::getSku));
        return result;
    }

    public List<String> listCategories() {
        List<String> categories = new ArrayList<>();
        for (product p : hashTable.values()) {
            if (!categories.contains(p.getCategory())) {
                categories.add(p.getCategory());
            }
        }
        categories.sort(String::compareToIgnoreCase);
        return categories;
    }

    // Đọc/ghi CSV của module; thuật toán nghiệp vụ ở phía trên.
    public static class csv {
        private static final List<String> HEADERS = List.of(
                "sku", "name", "category", "price", "stock", "reorderLevel", "createdAt", "updatedAt");

        public List<product> load(Path csvPath) throws IOException {
            List<List<String>> rows = csv_utils.readAll(csvPath);
            List<product> products = new ArrayList<>();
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
                    products.add(new product(sku, name, category, price, stock, reorderLevel, createdAt, updatedAt));
                }
            }
            return products;
        }

        public void save(Path csvPath, List<product> products) throws IOException {
            List<List<String>> rows = new ArrayList<>(products.size());
            for (product p : products) {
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
            csv_utils.writeAllAtomically(csvPath, HEADERS, rows);
        }
    }
}
