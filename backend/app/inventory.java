package stockflow.app;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import stockflow.benchmark.bench;
import stockflow.members.m1.hash;
import stockflow.members.m1.hash_view;
import stockflow.members.m1.products;
import stockflow.members.m2.avl;
import stockflow.members.m2.check;
import stockflow.members.m3.revenue;
import stockflow.members.m3.transactions;
import stockflow.members.m4.alerts;
import stockflow.members.m4.heap;
import stockflow.shared.api_error;
import stockflow.shared.json;
import stockflow.shared.product;
import stockflow.shared.stock_status;
import stockflow.shared.transaction;

// Tích hợp chung theo chức năng; xem PLAN mục 5. M4 giữ khởi tạo và khóa.
// Một trạng thái kho dùng chung, một khóa cho toàn bộ mỗi thao tác công khai.
public final class inventory {
    final inventory_csv inventory_csv = new inventory_csv(this);
    final actions actions = new actions(this);
    final lab lab = new lab(this);
    static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    final Path sampleDir;
    final Path workDir;
    final hash hashTable = new hash();
    final products productService = new products(hashTable);
    final products.csv productStorage = new products.csv();
    final check consistencyChecker = new check();
    hash hashSandbox = new hash(4, 0.75);
    final avl priceAvl = new avl();
    final transactions transactionService = new transactions();
    final transactions.csv transactionStorage = new transactions.csv();
    final revenue revenueService = new revenue();
    final heap stockMinHeap = new heap();
    final alerts alertService = new alerts(stockMinHeap);
    final bench benchmarkService = new bench();
    final List<Map<String, Object>> operationLogs = new ArrayList<>();
    final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    String lastLoadAt = "";
    long logCounter = 1;

    public inventory(Path sampleDir, Path workDir) {
        this.sampleDir = sampleDir;
        this.workDir = workDir;
        write(() -> { inventory_csv.initializeData(); return null; });
    }

    public Object dispatch(String action, Map<String, Object> data) {
        Map<String, Object> payload = data == null ? Map.of() : data;
        return switch (action) {
            case "health" -> getHealth();
            case "ping" -> Map.of("ok", true);
            case "dashboard" -> getDashboard();
            case "products" -> listProducts(payload);
            case "product_lookup" -> lookupProduct(payload);
            case "product_detail" -> getProductDetail(payload);
            case "product_create" -> createProduct(payload);
            case "product_update" -> updateProduct(payload);
            case "product_delete" -> deleteProduct(payload);
            case "price_range" -> searchByPriceRange(payload);
            case "stock_in" -> stockIn(payload);
            case "stock_out" -> stockOut(payload);
            case "transaction_history" -> getTransactionHistory(payload);
            case "transaction_undo" -> undoLatestTransaction(payload);
            case "low_stock" -> getLowStockAlerts();
            case "top_low_stock" -> getTopLowStock(payload);
            case "revenue_daily" -> getRevenueDaily();
            case "revenue_monthly" -> getRevenueMonthly();
            case "hash_snapshot" -> getHashSnapshot(payload);
            case "hash_rehash_demo" -> stockflow.members.m1.demo.buildRehashTransitionDemo();
            case "hash_sandbox" -> runHashSandbox(payload);
            case "consistency_check" -> checkConsistency();
            case "hash_benchmark_m1" -> runM1HashBenchmark(payload);
            case "avl_snapshot" -> getAvlSnapshot(payload);
            case "heap_snapshot" -> getHeapSnapshot(payload);
            case "stack_snapshot" -> getStackSnapshot(payload);
            case "benchmark_run" -> runBenchmark(payload);
            case "benchmark_history" -> benchmarkService.getHistory();
            case "logs" -> getLogs();
            case "reset" -> resetData();
            default -> throw new api_error(400, "Action không được hỗ trợ: " + action);
        };
    }

    public Map<String, Object> getDashboard() {
        return read(() -> {
            List<product> all = hashTable.values();
            long totalStock = 0;
            int lowStockCount = 0;
            int outOfStockCount = 0;
            for (product p : all) {
                totalStock += p.getStock();
                stock_status status = p.getStatus();
                if (status == stock_status.OUT_OF_STOCK) {
                    outOfStockCount++;
                } else if (status == stock_status.LOW_STOCK) {
                    lowStockCount++;
                }
            }
            Map<String, Object> revSummary = revenueService.buildSummary(transactionService.getAllHistory(), all);
            product minProduct = stockMinHeap.peek();
            Map<String, Object> dsaHealth = new LinkedHashMap<>();
            dsaHealth.put("hashKeys", hashTable.size());
            dsaHealth.put("hashCapacity", hashTable.capacity());
            dsaHealth.put("hashLoadFactor", Math.round(hashTable.loadFactor() * 10000.0) / 10000.0);
            dsaHealth.put("hashCollisions", hashTable.getCollisionEntriesCount());
            dsaHealth.put("avlNodes", priceAvl.size());
            dsaHealth.put("avlHeight", priceAvl.getHeight());
            dsaHealth.put("heapNodes", stockMinHeap.size());
            dsaHealth.put("heapMinSku", minProduct == null ? "" : minProduct.getSku());
            dsaHealth.put("heapMinStock", minProduct == null ? 0 : minProduct.getStock());
            dsaHealth.put("stackSize", transactionService.getUndoStack().size());
            List<Map<String, Object>> recentTxs = new ArrayList<>();
            for (transaction tx : transactionService.queryHistory("", "all", "all", 8)) {
                recentTxs.add(tx.toMap());
            }

            List<Map<String, Object>> topLow = new ArrayList<>();
            for (product p : alertService.getTopLowestStock(5)) {
                topLow.add(p.toMap());
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("totalProducts", all.size());
            result.put("totalStock", totalStock);
            result.put("lowStockCount", lowStockCount);
            result.put("outOfStockCount", outOfStockCount);
            result.put("totalRevenue", revSummary.get("totalRevenue"));
            result.put("totalInventoryValue", revSummary.get("totalInventoryValue"));
            result.put("totalTransactions", revSummary.get("totalTransactions"));
            result.put("totalInQuantity", revSummary.get("totalInQuantity"));
            result.put("totalOutQuantity", revSummary.get("totalOutQuantity"));
            result.put("dsaHealth", dsaHealth);
            result.put("recentTransactions", recentTxs);
            result.put("topLowestStock", topLow);
            return result;
        });
    }

    public Map<String, Object> getHealth() {
        return read(() -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("mode", "live");
            map.put("runtime", "Java 17");
            map.put("app", "StockFlow");
            map.put("lastLoadAt", lastLoadAt);
            map.put("productCount", hashTable.size());
            map.put("transactionCount", transactionService.getAllHistory().size());
            map.put("undoStackSize", transactionService.getUndoStack().size());
            map.put("avlBalanced", priceAvl.isValidAvl());
            map.put("heapValid", stockMinHeap.isValidMinHeap());
            map.put("consistent", lab.verifyConsistencyUnlocked().consistent);
            return map;
        });
    }
    public Map<String, Object> listProducts(Map<String, Object> payload) {
        return read(() -> {
            String category = json.optionalString(payload, "category", "all");
            String status = json.optionalString(payload, "status", "all");
            String keyword = json.optionalString(payload, "keyword", "");
            int page = Math.max(1, json.optionalInt(payload, "page", 1));
            int pageSize = json.optionalInt(payload, "pageSize", 0);
            List<product> filtered = productService.listProducts(category, status, keyword);
            int total = filtered.size();
            List<product> slice;
            if (pageSize > 0) {
                int safeSize = Math.min(pageSize, 500);
                int from = (int) Math.min((long) (page - 1) * safeSize, total);
                int to = Math.min(from + safeSize, total);
                slice = filtered.subList(from, to);
            } else {
                slice = filtered;
            }

            List<Map<String, Object>> items = new ArrayList<>(slice.size());
            for (product p : slice) {
                items.add(p.toMap());
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("items", items);
            response.put("total", total);
            response.put("categories", productService.listCategories());
            return response;
        });
    }
    public Map<String, Object> lookupProduct(Map<String, Object> payload) {
        return read(() -> {
            String sku = json.requireString(payload, "sku");
            hash_view.LookupResult res = productService.lookupWithTrace(sku);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("product", res.product == null ? null : res.product.toMap());
            out.put("trace", res.trace.toMap());
            return out;
        });
    }
    public Map<String, Object> getProductDetail(Map<String, Object> payload) {
        return read(() -> {
            String sku = json.requireString(payload, "sku");
            product product = productService.requireBySku(sku);
            List<Map<String, Object>> txs = new ArrayList<>();
            for (transaction tx : transactionService.queryHistory(product.getSku(), "all", "all", 0)) {
                if (tx.getSku().equalsIgnoreCase(product.getSku())) {
                    txs.add(tx.toMap());
                    if (txs.size() == 25) break;
                }
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("product", product.toMap());
            out.put("transactions", txs);
            return out;
        });
    }
    public Map<String, Object> searchByPriceRange(Map<String, Object> payload) {
        return read(() -> {
            long minPrice = json.requireLong(payload, "minPrice");
            long maxPrice = json.requireLong(payload, "maxPrice");
            int limit = json.optionalInt(payload, "limit", 500);
            if (minPrice < 0 || maxPrice < 0) {
                throw new api_error(400, "Khoảng giá không được chứa số âm.");
            }
            if (minPrice > maxPrice) {
                throw new api_error(400, "Giá tối thiểu không được lớn hơn giá tối đa.");
            }
            avl.RangeSearchResult res = priceAvl.rangeSearch(minPrice, maxPrice);
            int totalMatches = res.products.size();
            int take = limit <= 0 ? totalMatches : Math.min(limit, totalMatches);
            List<Map<String, Object>> items = new ArrayList<>(take);
            for (int i = 0; i < take; i++) {
                items.add(res.products.get(i).toMap());
            }

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("minPrice", minPrice);
            out.put("maxPrice", maxPrice);
            out.put("totalMatches", totalMatches);
            out.put("visitedNodes", res.visitedNodes);
            out.put("totalNodes", res.totalNodes);
            out.put("elapsedMs", res.elapsedMs);
            out.put("complexity", "O(log n + k)");
            out.put("items", items);
            return out;
        });
    }
    public Map<String, Object> createProduct(Map<String, Object> payload) { return write(() -> actions.createProduct(payload)); }
    public Map<String, Object> updateProduct(Map<String, Object> payload) { return write(() -> actions.updateProduct(payload)); }
    public Map<String, Object> deleteProduct(Map<String, Object> payload) { return write(() -> actions.deleteProduct(payload)); }
    public Map<String, Object> stockIn(Map<String, Object> payload) { return write(() -> actions.stockIn(payload)); }
    public Map<String, Object> stockOut(Map<String, Object> payload) { return write(() -> actions.stockOut(payload)); }
    public Map<String, Object> undoLatestTransaction() { return write(() -> actions.undoLatestTransaction()); }
    public Map<String, Object> undoLatestTransaction(Map<String, Object> payload) { return write(() -> actions.undoLatestTransaction(payload)); }
    public Map<String, Object> getTransactionHistory(Map<String, Object> payload) {
        return read(() -> {
            String sku = json.optionalString(payload, "sku", "");
            String type = json.optionalString(payload, "type", "all");
            String status = json.optionalString(payload, "status", "all");
            int limit = json.optionalInt(payload, "limit", 200);
            List<transaction> rows = transactionService.queryHistory(sku, type, status, limit);
            List<Map<String, Object>> items = new ArrayList<>(rows.size());
            for (transaction tx : rows) {
                items.add(tx.toMap());
            }
            transaction topUndoable = transactionService.getUndoStack().peek();
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("total", transactionService.getAllHistory().size());
            out.put("filteredCount", items.size());
            out.put("undoStackSize", transactionService.getUndoStack().size());
            out.put("topUndoable", topUndoable == null ? null : topUndoable.toMap());
            out.put("items", items);
            return out;
        });
    }
    public Map<String, Object> getLowStockAlerts() {
        return read(() -> alertService.buildThresholdAlerts(hashTable.values()));
    }
    public Map<String, Object> getTopLowStock(Map<String, Object> payload) {
        return read(() -> {
            int k = json.optionalInt(payload, "k", 10);
            List<product> top = alertService.getTopLowestStock(k);
            List<Map<String, Object>> items = new ArrayList<>(top.size());
            for (product p : top) {
                items.add(p.toMap());
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("k", k);
            out.put("heapSize", stockMinHeap.size());
            out.put("items", items);
            return out;
        });
    }
    public Map<String, Object> getRevenueDaily() {
        return read(() -> revenueService.buildDailyReport(transactionService.getAllHistory(), hashTable.values()));
    }
    public Map<String, Object> getRevenueMonthly() {
        return read(() -> revenueService.buildMonthlyReport(transactionService.getAllHistory(), hashTable.values()));
    }
    public Map<String, Object> getHashSnapshot(Map<String, Object> payload) { return read(() -> lab.getHashSnapshot(payload)); }
    public Map<String, Object> runHashSandbox(Map<String, Object> payload) { return write(() -> lab.runHashSandbox(payload)); }
    public Map<String, Object> checkConsistency() { return read(() -> lab.checkConsistency()); }
    public Map<String, Object> runM1HashBenchmark(Map<String, Object> payload) { return lab.runM1HashBenchmark(payload); }
    public Map<String, Object> getAvlSnapshot(Map<String, Object> payload) { return read(() -> lab.getAvlSnapshot(payload)); }
    public Map<String, Object> getHeapSnapshot(Map<String, Object> payload) { return read(() -> lab.getHeapSnapshot(payload)); }
    public Map<String, Object> getStackSnapshot(Map<String, Object> payload) { return read(() -> lab.getStackSnapshot(payload)); }
    public List<Map<String, Object>> runBenchmark(Map<String, Object> payload) { return lab.runBenchmark(payload); }
    public List<Map<String, Object>> getLogs() {
        return read(() -> new ArrayList<>(operationLogs));
    }
    public boolean resetData() { return write(() -> inventory_csv.resetData()); }

    <T> T read(java.util.function.Supplier<T> work) {
        rwLock.readLock().lock();
        try { return work.get(); }
        finally { rwLock.readLock().unlock(); }
    }

    private <T> T write(java.util.function.Supplier<T> work) {
        rwLock.writeLock().lock();
        try { return work.get(); }
        finally { rwLock.writeLock().unlock(); }
    }
}
