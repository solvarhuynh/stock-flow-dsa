package stockflow.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.hash;
import stockflow.members.m1.hash_view;
import stockflow.members.m1.products;
import stockflow.members.m2.check;
import stockflow.benchmark.hash_bench;
import stockflow.shared.api_error;
import stockflow.shared.json;
import stockflow.shared.product;

// M1: Hash Sandbox; M2: kiểm tra/benchmark/AVL; M3: Stack; M4: Heap.
// Sandbox, snapshot và benchmark của các cấu trúc thật.
public class lab {
    private final inventory s;
    lab(inventory s) { this.s = s; }

    void resetHashSandboxUnlocked() {
        // Seed 3 items (including djb2 colliding pair SF-0Q0Q & SF-100Q) on a capacity-4 table (LF=0.75)
        // so the very next insert triggers a live rehash (4 -> 11) in DSA Lab!
        String ts = "2026-03-10T09:00:00";
        s.hashSandbox = new hash(4, 0.75);
        s.hashSandbox.put(new product("SF-0Q0Q", "Chuột không dây Pro", "Điện tử", 420_000L, 30, 10, ts, ts));
        s.hashSandbox.put(new product("SF-100Q", "Bàn phím cơ 75%", "Điện tử", 1_150_000L, 18, 5, ts, ts));
        s.hashSandbox.put(new product("SF-LAMP", "Đèn bàn LED", "Gia dụng", 310_000L, 25, 8, ts, ts));
    }

    Map<String, Object> getHashSnapshot(Map<String, Object> payload) {
        int limit = json.optionalInt(payload, "limit", 24);
        String key = json.optionalString(payload, "key", "");
        return s.hashTable.getSnapshot(limit, key);
    }

    Map<String, Object> runHashSandbox(Map<String, Object> payload) {
        String op = json.optionalString(payload, "op", "snapshot").toLowerCase();
        String focusSku = "";
        String message;
        hash_view.LookupTrace trace = null;
        boolean rehashed = false;

        switch (op) {
            case "snapshot" -> {
                message = "Đang xem bảng băm Sandbox (tách biệt hoàn toàn khỏi kho thật).";
            }
            case "reset" -> {
                resetHashSandboxUnlocked();
                message = "Đã đặt lại Sandbox về 3 sản phẩm ban đầu (capacity=4, LF=0.75).";
            }
            case "insert" -> {
                String sku = json.requireString(payload, "sku").toUpperCase();
                String name = json.optionalString(payload, "name", "Sản phẩm Sandbox");
                long price = json.optionalLong(payload, "price", 250_000L);
                if (price < 0) {
                    throw new api_error(400, "Giá sản phẩm không được âm.");
                }
                int beforeRehash = s.hashSandbox.getRehashCount();
                int oldCap = s.hashSandbox.capacity();
                String ts = products.nowIso();
                product p = new product(sku, name, "Sandbox", price, 10, 5, ts, ts);
                boolean inserted = s.hashSandbox.insertIfAbsent(p);
                if (!inserted) {
                    throw new api_error(409, "Mã SKU '" + sku + "' đã tồn tại trong Sandbox.");
                }
                rehashed = s.hashSandbox.getRehashCount() > beforeRehash;
                focusSku = sku;
                trace = s.hashSandbox.getWithTrace(sku).trace;
                message = rehashed
                        ? "Đã thêm " + sku + " — Vượt load factor 0.75 nên tự động REHASH (" + oldCap + " → " + s.hashSandbox.capacity() + ")!"
                        : "Đã thêm " + sku + " vào bucket [" + trace.bucketIndex + "].";
            }
            case "search" -> {
                String sku = json.requireString(payload, "sku").toUpperCase();
                focusSku = sku;
                hash_view.LookupResult res = s.hashSandbox.getWithTrace(sku);
                trace = res.trace;
                message = res.product != null
                        ? "Tìm thấy " + sku + " tại bucket [" + trace.bucketIndex + "] sau " + trace.comparisons + " phép so sánh."
                        : "Không tìm thấy " + sku + " tại bucket [" + trace.bucketIndex + "].";
            }
            case "delete" -> {
                String sku = json.requireString(payload, "sku").toUpperCase();
                product removed = s.hashSandbox.remove(sku);
                if (removed == null) {
                    throw new api_error(404, "Không tìm thấy SKU '" + sku + "' trong Sandbox để xóa.");
                }
                focusSku = sku;
                message = "Đã xóa " + sku + " khỏi Sandbox (dữ liệu kho thật không bị ảnh hưởng).";
            }
            default -> throw new api_error(400, "Thao tác Sandbox không hợp lệ: " + op);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("op", op);
        out.put("message", message);
        out.put("rehashed", rehashed);
        out.put("trace", trace == null ? null : trace.toMap());
        out.put("snapshot", s.hashSandbox.getSnapshot(64, focusSku));
        return out;
    }

    Map<String, Object> checkConsistency() { return verifyConsistencyUnlocked().toMap(); }

    check.ConsistencyReport verifyConsistencyUnlocked() {
        return s.consistencyChecker.verifyAll(
                s.hashTable,
                s.priceAvl.inOrder(),
                s.priceAvl.size(),
                s.priceAvl.isValidAvl(),
                s.stockMinHeap.size(),
                s.stockMinHeap.isValidMinHeap(),
                s.stockMinHeap.peek());
    }

    Map<String, Object> runM1HashBenchmark(Map<String, Object> payload) {
        int iterations = json.optionalInt(payload, "iterations", 25);
        boolean warmup = json.optionalBoolean(payload, "warmup", true);
        Object rawSizes = payload.get("sizes");
        List<Integer> sizes = new ArrayList<>();
        if (rawSizes instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Long l) {
                    sizes.add(l.intValue());
                } else if (item instanceof Integer i) {
                    sizes.add(i);
                }
            }
        }
        if (sizes.isEmpty()) {
            sizes = List.of(100, 1_000, 10_000, 100_000);
        }
        return hash_bench.runFullSuite(sizes, iterations, warmup);
    }

    Map<String, Object> getAvlSnapshot(Map<String, Object> payload) {
        int maxDepth = json.optionalInt(payload, "maxDepth", 4);
        Long minPrice = payload.containsKey("minPrice") && payload.get("minPrice") != null
                ? json.requireLong(payload, "minPrice")
                : null;
        Long maxPrice = payload.containsKey("maxPrice") && payload.get("maxPrice") != null
                ? json.requireLong(payload, "maxPrice")
                : null;
        return s.priceAvl.getSnapshot(maxDepth, minPrice, maxPrice);
    }

    Map<String, Object> getHeapSnapshot(Map<String, Object> payload) {
        int maxNodes = json.optionalInt(payload, "maxNodes", 15);
        return s.stockMinHeap.getSnapshot(maxNodes);
    }

    Map<String, Object> getStackSnapshot(Map<String, Object> payload) {
        int limit = json.optionalInt(payload, "limit", 15);
        return s.transactionService.getUndoStack().getSnapshot(limit);
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> runBenchmark(Map<String, Object> payload) {
        String operation = json.requireString(payload, "operation");
        int iterations = json.optionalInt(payload, "iterations", 20);
        boolean warmup = json.optionalBoolean(payload, "warmup", true);
        Object rawSizes = payload.get("sizes");
        List<Integer> sizes = new ArrayList<>();
        if (rawSizes instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Long l) {
                    sizes.add(l.intValue());
                } else if (item instanceof Integer i) {
                    sizes.add(i);
                } else {
                    throw new api_error(400, "Mỗi phần tử trong sizes phải là số nguyên.");
                }
            }
        } else {
            sizes = List.of(100, 1_000, 10_000);
        }

        List<product> snapshot;
        snapshot = s.read(() -> s.hashTable.values());
        return s.benchmarkService.run(operation, snapshot, sizes, iterations, warmup);
    }
}
