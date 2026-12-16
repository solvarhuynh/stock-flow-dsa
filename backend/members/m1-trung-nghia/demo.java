package stockflow.members.m1;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.json;
import stockflow.shared.product;

public class demo {

    public static Map<String, Object> buildRehashTransitionDemo() {
        String ts = "2026-03-10T09:00:00";
        hash mini = new hash(4, 0.75);
        List<product> initialItems = List.of(
                new product("SF-0Q0Q", "Chuột không dây Pro", "Điện tử", 420_000L, 30, 10, ts, ts),
                new product("SF-100Q", "Bàn phím cơ 75%", "Điện tử", 1_150_000L, 18, 5, ts, ts), // collides with SF-0Q0Q in djb2!
                new product("SF-LAMP", "Đèn bàn LED", "Gia dụng", 310_000L, 25, 8, ts, ts)
        );
        for (product p : initialItems) {
            mini.put(p);
        }
        Map<String, Object> beforeRehash = mini.getFullSnapshot();

        // Inserting the 4th item makes (3+1)/4 = 1.0 > 0.75 -> triggers rehash to next prime (11)
        product trigger = new product("SF-HUB7", "USB-C Hub 7-Port", "Điện tử", 680_000L, 40, 10, ts, ts);
        mini.put(trigger);
        Map<String, Object> afterRehash = mini.getFullSnapshot();
        Map<String, Object> demo = new LinkedHashMap<>();
        demo.put("triggerProduct", trigger.toMap());
        demo.put("explanation",
                "Bảng bắt đầu với capacity=4, ngưỡng loadFactor=0.75. Sau 3 sản phẩm (trong đó SF-0Q0Q và SF-100Q cố ý va chạm cùng hash djb2), "
                        + "khi thêm sản phẩm thứ 4 (SF-HUB7), hệ số tải 4/4 = 1.0 > 0.75 nên tự động rehash lên số nguyên tố tiếp theo capacity=11.");
        demo.put("beforeRehash", beforeRehash);
        demo.put("afterRehash", afterRehash);
        return demo;
    }

    public static Map<String, Object> runDemo(Map<String, Object> input) throws Exception {
        String csvPathStr = json.optionalString(input, "csvPath", "data/sample/demo-small/products.csv");
        String lookupSku = json.optionalString(input, "sku", "");
        products.csv storage = new products.csv();
        List<product> loaded = storage.load(Path.of(csvPathStr));
        hash table = new hash(8, 0.75);
        for (product p : loaded) {
            table.put(p);
        }

        if (lookupSku.isEmpty() && !loaded.isEmpty()) {
            lookupSku = loaded.get(0).getSku();
        }
        hash_view.LookupResult lookup = table.getWithTrace(lookupSku);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", "M1 - Huỳnh Trung Nghĩa (24133903)");
        result.put("role", "Sản phẩm, bảng băm và tra cứu SKU");
        result.put("structure", "hash (Separate Chaining + Rehash)");
        result.put("loadedProducts", loaded.size());
        result.put("tableCapacity", table.capacity());
        result.put("loadFactor", Math.round(table.loadFactor() * 10000.0) / 10000.0);
        result.put("rehashCount", table.getRehashCount());
        result.put("collisionBuckets", table.getCollisionBucketsCount());
        result.put("collisionEntries", table.getCollisionEntriesCount());
        result.put("maxChainLength", table.getMaxChainLength());
        result.put("chainDistribution", table.getChainLengthDistribution());
        result.put("lookupSku", lookupSku);
        result.put("product", lookup.product == null ? null : lookup.product.toMap());
        result.put("trace", lookup.trace.toMap());
        result.put("rehashDemo", buildRehashTransitionDemo());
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
        stockflow.app.console.print("m1", runDemo(input));
    }
}
