package stockflow.members.m1;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.JsonUtils;
import stockflow.shared.Product;

/**
 * Standalone and API demo for M1 - Huynh Trung Nghia (ProductHashTable & CSV Storage).
 */
public class M1Demo {
    public static Map<String, Object> runDemo(Map<String, Object> input) throws Exception {
        String csvPathStr = JsonUtils.optionalString(input, "csvPath", "backend/data/sample/demo-small/products.csv");
        String lookupSku = JsonUtils.optionalString(input, "sku", "");

        ProductCsvStorage storage = new ProductCsvStorage();
        List<Product> loaded = storage.load(Path.of(csvPathStr));

        ProductHashTable table = new ProductHashTable(8, 0.75);
        for (Product p : loaded) {
            table.put(p);
        }

        if (lookupSku.isEmpty() && !loaded.isEmpty()) {
            lookupSku = loaded.get(0).getSku();
        }
        ProductHashTable.LookupResult lookup = table.getWithTrace(lookupSku);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M1 - Huỳnh Trung Nghĩa (24133903)");
        result.put("structure", "ProductHashTable (Separate Chaining + Rehash)");
        result.put("loadedProducts", loaded.size());
        result.put("tableCapacity", table.capacity());
        result.put("loadFactor", Math.round(table.loadFactor() * 10000.0) / 10000.0);
        result.put("rehashCount", table.getRehashCount());
        result.put("collisionBuckets", table.getCollisionBucketsCount());
        result.put("maxChainLength", table.getMaxChainLength());
        result.put("lookupSku", lookupSku);
        result.put("product", lookup.product == null ? null : lookup.product.toMap());
        result.put("trace", lookup.trace.toMap());
        return result;
    }

    public static void main(String[] args) throws Exception {
        Map<String, Object> input = new LinkedHashMap<>();
        if (args.length >= 1 && !args[0].isBlank()) {
            input.put("sku", args[0]);
        }
        if (args.length >= 2 && !args[1].isBlank()) {
            input.put("csvPath", args[1]);
        }
        Map<String, Object> output = runDemo(input);
        System.out.println(JsonUtils.stringify(output));
    }
}
