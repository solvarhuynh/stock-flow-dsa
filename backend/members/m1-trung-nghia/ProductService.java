package stockflow.members.m1;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import stockflow.shared.ApiException;
import stockflow.shared.Product;

/**
 * Product validation and CRUD helper backed by ProductHashTable.
 * Note: Application-wide mutations go through InventoryService to keep AVL and MinHeap in sync.
 *
 * Member: M1 - Huynh Trung Nghia (24133903)
 */
public class ProductService {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private final ProductHashTable hashTable;

    public ProductService(ProductHashTable hashTable) {
        this.hashTable = hashTable;
    }

    public ProductHashTable getHashTable() {
        return hashTable;
    }

    public static String nowIso() {
        return LocalDateTime.now().format(ISO_FORMAT);
    }

    public Product validateAndBuildNew(
            String rawSku, String rawName, String rawCategory, long price, int stock, int reorderLevel) {
        String sku = rawSku == null ? "" : rawSku.trim().toUpperCase();
        String name = rawName == null ? "" : rawName.trim();
        String category = rawCategory == null ? "" : rawCategory.trim();

        if (sku.isEmpty()) {
            throw new ApiException(400, "Mã SKU không được để trống.");
        }
        if (sku.length() > 64) {
            throw new ApiException(400, "Mã SKU tối đa 64 ký tự.");
        }
        if (name.isEmpty()) {
            throw new ApiException(400, "Tên sản phẩm không được để trống.");
        }
        if (category.isEmpty()) {
            throw new ApiException(400, "Danh mục sản phẩm không được để trống.");
        }
        if (price < 0) {
            throw new ApiException(400, "Giá sản phẩm không được âm.");
        }
        if (stock < 0) {
            throw new ApiException(400, "Tồn kho ban đầu không được âm.");
        }
        if (reorderLevel < 0) {
            throw new ApiException(400, "Ngưỡng cảnh báo tồn kho không được âm.");
        }
        if (hashTable.containsKey(sku)) {
            throw new ApiException(409, "Mã SKU '" + sku + "' đã tồn tại trong hệ thống.");
        }
        String now = nowIso();
        return new Product(sku, name, category, price, stock, reorderLevel, now, now);
    }

    public void validateUpdateFields(String name, String category, long price, int reorderLevel) {
        if (name == null || name.trim().isEmpty()) {
            throw new ApiException(400, "Tên sản phẩm không được để trống.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new ApiException(400, "Danh mục sản phẩm không được để trống.");
        }
        if (price < 0) {
            throw new ApiException(400, "Giá sản phẩm không được âm.");
        }
        if (reorderLevel < 0) {
            throw new ApiException(400, "Ngưỡng cảnh báo tồn kho không được âm.");
        }
    }

    public Product requireBySku(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            throw new ApiException(400, "Mã SKU không được để trống.");
        }
        Product found = hashTable.get(sku);
        if (found == null) {
            throw new ApiException(404, "Không tìm thấy sản phẩm với mã SKU: " + sku.trim());
        }
        return found;
    }

    public ProductHashTable.LookupResult lookupWithTrace(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            throw new ApiException(400, "Mã SKU không được để trống.");
        }
        return hashTable.getWithTrace(sku);
    }

    public List<Product> listProducts(String category, String status, String keyword) {
        String catFilter = (category == null || category.equalsIgnoreCase("all")) ? "" : category.trim().toLowerCase();
        String statusFilter = (status == null || status.equalsIgnoreCase("all")) ? "" : status.trim().toLowerCase();
        String kwFilter = keyword == null ? "" : keyword.trim().toLowerCase();

        List<Product> result = new ArrayList<>();
        for (Product p : hashTable.values()) {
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
        result.sort(Comparator.comparing(Product::getSku));
        return result;
    }

    public List<String> listCategories() {
        List<String> categories = new ArrayList<>();
        for (Product p : hashTable.values()) {
            if (!categories.contains(p.getCategory())) {
                categories.add(p.getCategory());
            }
        }
        categories.sort(String::compareToIgnoreCase);
        return categories;
    }
}
