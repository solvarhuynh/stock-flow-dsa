package stockflow.members.m4;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import stockflow.benchmark.BenchmarkService;
import stockflow.members.m1.ProductCsvStorage;
import stockflow.members.m1.ProductHashTable;
import stockflow.members.m1.ProductService;
import stockflow.members.m2.PriceAVLTree;
import stockflow.members.m3.RevenueService;
import stockflow.members.m3.TransactionCsvStorage;
import stockflow.members.m3.TransactionService;
import stockflow.shared.ApiException;
import stockflow.shared.JsonUtils;
import stockflow.shared.Product;
import stockflow.shared.StockStatus;
import stockflow.shared.Transaction;

/**
 * Central synchronized InventoryService coordinating all 4 member modules:
 * - M1: ProductHashTable + ProductService + ProductCsvStorage
 * - M2: PriceAVLTree
 * - M3: TransactionService + TransactionStack + RevenueService + TransactionCsvStorage
 * - M4: StockMinHeap + AlertService + Integration
 *
 * Ensures single source of truth, strict cross-structure synchronization,
 * thread safety (ReentrantReadWriteLock), and atomic CSV persistence with rollback.
 *
 * Member: M4 - Phung Anh Khoi (25110244)
 */
public class InventoryService {
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final Path sampleDir;
    private final Path workDir;

    private final ProductHashTable hashTable = new ProductHashTable();
    private final ProductService productService = new ProductService(hashTable);
    private final ProductCsvStorage productStorage = new ProductCsvStorage();

    private final PriceAVLTree priceAvl = new PriceAVLTree();

    private final TransactionService transactionService = new TransactionService();
    private final TransactionCsvStorage transactionStorage = new TransactionCsvStorage();
    private final RevenueService revenueService = new RevenueService();

    private final StockMinHeap stockMinHeap = new StockMinHeap();
    private final AlertService alertService = new AlertService(stockMinHeap);

    private final BenchmarkService benchmarkService = new BenchmarkService();
    private final List<Map<String, Object>> operationLogs = new ArrayList<>();
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();

    private String lastLoadAt = "";
    private long logCounter = 1;

    public InventoryService(Path sampleDir, Path workDir) {
        this.sampleDir = sampleDir;
        this.workDir = workDir;
        initializeData();
    }

    private void initializeData() {
        rwLock.writeLock().lock();
        try {
            Files.createDirectories(workDir);
            Path localProducts = workDir.resolve("products.csv");
            Path localTransactions = workDir.resolve("transactions.csv");

            if (!Files.exists(localProducts)) {
                copyFromSample();
            }
            loadFromPaths(localProducts, localTransactions);
            addLog("info", "InventoryService",
                    "Khởi động StockFlow thành công: " + hashTable.size() + " sản phẩm, "
                            + transactionService.getAllHistory().size() + " giao dịch.");
        } catch (IOException ex) {
            throw new RuntimeException("Không thể khởi tạo dữ liệu StockFlow: " + ex.getMessage(), ex);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    private void copyFromSample() throws IOException {
        Files.createDirectories(workDir);
        Path sampleProducts = sampleDir.resolve("products.csv");
        Path sampleTransactions = sampleDir.resolve("transactions.csv");
        if (!Files.exists(sampleProducts)) {
            throw new IOException("Không tìm thấy dữ liệu mẫu: " + sampleProducts.toAbsolutePath());
        }
        Files.copy(sampleProducts, workDir.resolve("products.csv"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        if (Files.exists(sampleTransactions)) {
            Files.copy(sampleTransactions, workDir.resolve("transactions.csv"),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void loadFromPaths(Path productsPath, Path transactionsPath) throws IOException {
        List<Product> loadedProducts = productStorage.load(productsPath);
        List<Transaction> loadedTransactions = Files.exists(transactionsPath)
                ? transactionStorage.load(transactionsPath)
                : List.of();

        hashTable.clear();
        priceAvl.clear();
        stockMinHeap.clear();

        for (Product p : loadedProducts) {
            hashTable.put(p);
            priceAvl.insert(p);
            stockMinHeap.insert(p);
        }
        transactionService.loadHistory(loadedTransactions);
        lastLoadAt = LocalDateTime.now().format(ISO_FORMAT);
    }

    private void persistAll() throws IOException {
        productStorage.save(workDir.resolve("products.csv"), hashTable.values());
        transactionStorage.save(workDir.resolve("transactions.csv"), transactionService.getAllHistory());
    }

    private void persistProductsOnly() throws IOException {
        productStorage.save(workDir.resolve("products.csv"), hashTable.values());
    }

    private void addLog(String level, String source, String message) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", "LOG-" + (logCounter++));
        entry.put("at", LocalDateTime.now().format(ISO_FORMAT));
        entry.put("level", level);
        entry.put("source", source);
        entry.put("message", message);
        operationLogs.add(0, entry);
        if (operationLogs.size() > 100) {
            operationLogs.remove(operationLogs.size() - 1);
        }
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
            case "transaction_undo" -> undoLatestTransaction();
            case "low_stock" -> getLowStockAlerts();
            case "top_low_stock" -> getTopLowStock(payload);
            case "revenue_daily" -> getRevenueDaily();
            case "revenue_monthly" -> getRevenueMonthly();
            case "hash_snapshot" -> getHashSnapshot(payload);
            case "avl_snapshot" -> getAvlSnapshot(payload);
            case "heap_snapshot" -> getHeapSnapshot(payload);
            case "stack_snapshot" -> getStackSnapshot(payload);
            case "benchmark_run" -> runBenchmark(payload);
            case "benchmark_history" -> benchmarkService.getHistory();
            case "logs" -> getLogs();
            case "reset" -> resetData();
            default -> throw new ApiException(400, "Action không được hỗ trợ: " + action);
        };
    }

    // --- Read Operations ---

    public Map<String, Object> getHealth() {
        rwLock.readLock().lock();
        try {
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
            return map;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getDashboard() {
        rwLock.readLock().lock();
        try {
            List<Product> all = hashTable.values();
            long totalStock = 0;
            int lowStockCount = 0;
            int outOfStockCount = 0;
            for (Product p : all) {
                totalStock += p.getStock();
                StockStatus status = p.getStatus();
                if (status == StockStatus.OUT_OF_STOCK) {
                    outOfStockCount++;
                } else if (status == StockStatus.LOW_STOCK) {
                    lowStockCount++;
                }
            }
            Map<String, Object> revSummary = revenueService.buildSummary(transactionService.getAllHistory(), all);
            Product minProduct = stockMinHeap.peek();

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
            for (Transaction tx : transactionService.queryHistory("", "all", "all", 8)) {
                recentTxs.add(tx.toMap());
            }

            List<Map<String, Object>> topLow = new ArrayList<>();
            for (Product p : alertService.getTopLowestStock(5)) {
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
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> listProducts(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            String category = JsonUtils.optionalString(payload, "category", "all");
            String status = JsonUtils.optionalString(payload, "status", "all");
            String keyword = JsonUtils.optionalString(payload, "keyword", "");
            int page = Math.max(1, JsonUtils.optionalInt(payload, "page", 1));
            int pageSize = JsonUtils.optionalInt(payload, "pageSize", 0);

            List<Product> filtered = productService.listProducts(category, status, keyword);
            int total = filtered.size();

            List<Product> slice;
            if (pageSize > 0) {
                int safeSize = Math.min(pageSize, 500);
                int from = Math.min((page - 1) * safeSize, total);
                int to = Math.min(from + safeSize, total);
                slice = filtered.subList(from, to);
            } else {
                slice = filtered;
            }

            List<Map<String, Object>> items = new ArrayList<>(slice.size());
            for (Product p : slice) {
                items.add(p.toMap());
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("items", items);
            response.put("total", total);
            response.put("categories", productService.listCategories());
            return response;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> lookupProduct(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            String sku = JsonUtils.requireString(payload, "sku");
            ProductHashTable.LookupResult res = productService.lookupWithTrace(sku);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("product", res.product == null ? null : res.product.toMap());
            out.put("trace", res.trace.toMap());
            return out;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getProductDetail(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            String sku = JsonUtils.requireString(payload, "sku");
            Product product = productService.requireBySku(sku);
            List<Map<String, Object>> txs = new ArrayList<>();
            for (Transaction tx : transactionService.queryHistory(product.getSku(), "all", "all", 25)) {
                if (tx.getSku().equalsIgnoreCase(product.getSku())) {
                    txs.add(tx.toMap());
                }
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("product", product.toMap());
            out.put("transactions", txs);
            return out;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> searchByPriceRange(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            long minPrice = JsonUtils.requireLong(payload, "minPrice");
            long maxPrice = JsonUtils.requireLong(payload, "maxPrice");
            int limit = JsonUtils.optionalInt(payload, "limit", 500);
            if (minPrice < 0 || maxPrice < 0) {
                throw new ApiException(400, "Khoảng giá không được chứa số âm.");
            }
            if (minPrice > maxPrice) {
                throw new ApiException(400, "Giá tối thiểu không được lớn hơn giá tối đa.");
            }
            PriceAVLTree.RangeSearchResult res = priceAvl.rangeSearch(minPrice, maxPrice);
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
        } finally {
            rwLock.readLock().unlock();
        }
    }

    // --- Write Operations (strict cross-structure sync + atomic persistence) ---

    public Map<String, Object> createProduct(Map<String, Object> payload) {
        rwLock.writeLock().lock();
        try {
            String sku = JsonUtils.requireString(payload, "sku");
            String name = JsonUtils.requireString(payload, "name");
            String category = JsonUtils.requireString(payload, "category");
            long price = JsonUtils.requireLong(payload, "price");
            int stock = JsonUtils.requireInt(payload, "stock");
            int reorderLevel = JsonUtils.optionalInt(payload, "reorderLevel", 10);

            // 1. Validate
            Product product = productService.validateAndBuildNew(sku, name, category, price, stock, reorderLevel);
            // 2. Hash Table
            hashTable.put(product);
            // 3. AVL Tree
            priceAvl.insert(product);
            // 4. Min Heap
            stockMinHeap.insert(product);
            // 5. Persist (rollback on I/O failure)
            try {
                persistProductsOnly();
            } catch (IOException ioEx) {
                hashTable.remove(product.getSku());
                priceAvl.delete(product.getPrice(), product.getSku());
                stockMinHeap.remove(product.getSku());
                throw new ApiException(500, "Lưu sản phẩm thất bại: " + ioEx.getMessage());
            }
            addLog("success", "M1/Product", "Thêm sản phẩm " + product.getSku() + " (" + product.getName() + ").");
            return product.toMap();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Map<String, Object> updateProduct(Map<String, Object> payload) {
        rwLock.writeLock().lock();
        try {
            String sku = JsonUtils.requireString(payload, "sku");
            Product product = productService.requireBySku(sku);

            String newName = JsonUtils.optionalString(payload, "name", product.getName());
            String newCategory = JsonUtils.optionalString(payload, "category", product.getCategory());
            long newPrice = JsonUtils.optionalLong(payload, "price", product.getPrice());
            int newReorder = JsonUtils.optionalInt(payload, "reorderLevel", product.getReorderLevel());

            productService.validateUpdateFields(newName, newCategory, newPrice, newReorder);

            String oldName = product.getName();
            String oldCategory = product.getCategory();
            long oldPrice = product.getPrice();
            int oldReorder = product.getReorderLevel();
            String oldUpdated = product.getUpdatedAt();

            // Must remove old (oldPrice, sku) from AVL BEFORE mutating price
            boolean priceChanged = newPrice != oldPrice;
            if (priceChanged) {
                priceAvl.delete(oldPrice, product.getSku());
            }
            product.setName(newName);
            product.setCategory(newCategory);
            product.setPrice(newPrice);
            product.setReorderLevel(newReorder);
            product.setUpdatedAt(ProductService.nowIso());
            if (priceChanged) {
                priceAvl.insert(product);
            }

            try {
                persistProductsOnly();
            } catch (IOException ioEx) {
                if (priceChanged) {
                    priceAvl.delete(newPrice, product.getSku());
                }
                product.setName(oldName);
                product.setCategory(oldCategory);
                product.setPrice(oldPrice);
                product.setReorderLevel(oldReorder);
                product.setUpdatedAt(oldUpdated);
                if (priceChanged) {
                    priceAvl.insert(product);
                }
                throw new ApiException(500, "Cập nhật sản phẩm thất bại: " + ioEx.getMessage());
            }
            addLog("info", "M1/M2", "Cập nhật sản phẩm " + product.getSku()
                    + (priceChanged ? " (giá: " + oldPrice + " -> " + newPrice + ")" : "."));
            return product.toMap();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Map<String, Object> deleteProduct(Map<String, Object> payload) {
        rwLock.writeLock().lock();
        try {
            String sku = JsonUtils.requireString(payload, "sku");
            Product existing = productService.requireBySku(sku);

            // Remove from all active indices (keep historical transactions intact for audit)
            hashTable.remove(existing.getSku());
            priceAvl.delete(existing.getPrice(), existing.getSku());
            stockMinHeap.remove(existing.getSku());

            try {
                persistProductsOnly();
            } catch (IOException ioEx) {
                hashTable.put(existing);
                priceAvl.insert(existing);
                stockMinHeap.insert(existing);
                throw new ApiException(500, "Xóa sản phẩm thất bại: " + ioEx.getMessage());
            }
            addLog("warning", "M1/Product", "Đã xóa sản phẩm " + existing.getSku() + " (giữ nguyên lịch sử giao dịch).");
            return Map.of("deleted", true, "sku", existing.getSku());
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Map<String, Object> stockIn(Map<String, Object> payload) {
        rwLock.writeLock().lock();
        try {
            String sku = JsonUtils.requireString(payload, "sku");
            int quantity = JsonUtils.requireInt(payload, "quantity");
            String note = JsonUtils.optionalString(payload, "note", "");

            Product product = productService.requireBySku(sku);
            Transaction tx = transactionService.recordStockIn(product, quantity, note);
            stockMinHeap.update(product);

            try {
                persistAll();
            } catch (IOException ioEx) {
                transactionService.rollbackLastRecorded(product, tx);
                stockMinHeap.update(product);
                throw new ApiException(500, "Lưu giao dịch nhập kho thất bại: " + ioEx.getMessage());
            }

            addLog("success", "M3/StockIn", "Nhập +" + quantity + " " + product.getSku()
                    + " (tồn: " + tx.getStockBefore() + " -> " + tx.getStockAfter() + ").");
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("product", product.toMap());
            res.put("transaction", tx.toMap());
            res.put("undoStackSize", transactionService.getUndoStack().size());
            return res;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Map<String, Object> stockOut(Map<String, Object> payload) {
        rwLock.writeLock().lock();
        try {
            String sku = JsonUtils.requireString(payload, "sku");
            int quantity = JsonUtils.requireInt(payload, "quantity");
            String note = JsonUtils.optionalString(payload, "note", "");

            Product product = productService.requireBySku(sku);
            Transaction tx = transactionService.recordStockOut(product, quantity, note);
            stockMinHeap.update(product);

            try {
                persistAll();
            } catch (IOException ioEx) {
                transactionService.rollbackLastRecorded(product, tx);
                stockMinHeap.update(product);
                throw new ApiException(500, "Lưu giao dịch xuất kho thất bại: " + ioEx.getMessage());
            }

            addLog("info", "M3/StockOut", "Xuất -" + quantity + " " + product.getSku()
                    + " (tồn: " + tx.getStockBefore() + " -> " + tx.getStockAfter() + ").");
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("product", product.toMap());
            res.put("transaction", tx.toMap());
            res.put("undoStackSize", transactionService.getUndoStack().size());
            return res;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Map<String, Object> undoLatestTransaction() {
        rwLock.writeLock().lock();
        try {
            Transaction peeked = transactionService.getUndoStack().peek();
            if (peeked == null) {
                throw new ApiException(409, "Không còn giao dịch nào trong Stack để hoàn tác.");
            }
            Product target = hashTable.get(peeked.getSku());
            int stockBeforeUndo = target == null ? 0 : target.getStock();

            Transaction undone = transactionService.undoLatest(target);
            stockMinHeap.update(target);

            try {
                persistAll();
            } catch (IOException ioEx) {
                transactionService.rollbackUndo(target, undone, stockBeforeUndo);
                stockMinHeap.update(target);
                throw new ApiException(500, "Lưu trạng thái hoàn tác thất bại: " + ioEx.getMessage());
            }

            addLog("warning", "M3/Undo", "Đã hoàn tác " + undone.getId()
                    + " (" + undone.getType() + " " + undone.getQuantity() + " " + undone.getSku() + ").");
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("undoneTransaction", undone.toMap());
            res.put("product", target.toMap());
            res.put("undoStackSize", transactionService.getUndoStack().size());
            return res;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Map<String, Object> getTransactionHistory(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            String sku = JsonUtils.optionalString(payload, "sku", "");
            String type = JsonUtils.optionalString(payload, "type", "all");
            String status = JsonUtils.optionalString(payload, "status", "all");
            int limit = JsonUtils.optionalInt(payload, "limit", 200);

            List<Transaction> rows = transactionService.queryHistory(sku, type, status, limit);
            List<Map<String, Object>> items = new ArrayList<>(rows.size());
            for (Transaction tx : rows) {
                items.add(tx.toMap());
            }
            Transaction topUndoable = transactionService.getUndoStack().peek();

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("total", transactionService.getAllHistory().size());
            out.put("filteredCount", items.size());
            out.put("undoStackSize", transactionService.getUndoStack().size());
            out.put("topUndoable", topUndoable == null ? null : topUndoable.toMap());
            out.put("items", items);
            return out;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getLowStockAlerts() {
        rwLock.readLock().lock();
        try {
            return alertService.buildThresholdAlerts(hashTable.values());
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getTopLowStock(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            int k = JsonUtils.optionalInt(payload, "k", 10);
            List<Product> top = alertService.getTopLowestStock(k);
            List<Map<String, Object>> items = new ArrayList<>(top.size());
            for (Product p : top) {
                items.add(p.toMap());
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("k", k);
            out.put("heapSize", stockMinHeap.size());
            out.put("items", items);
            return out;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getRevenueDaily() {
        rwLock.readLock().lock();
        try {
            return revenueService.buildDailyReport(transactionService.getAllHistory(), hashTable.values());
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getRevenueMonthly() {
        rwLock.readLock().lock();
        try {
            return revenueService.buildMonthlyReport(transactionService.getAllHistory(), hashTable.values());
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getHashSnapshot(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            int limit = JsonUtils.optionalInt(payload, "limit", 24);
            String key = JsonUtils.optionalString(payload, "key", "");
            return hashTable.getSnapshot(limit, key);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getAvlSnapshot(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            int maxDepth = JsonUtils.optionalInt(payload, "maxDepth", 4);
            Long minPrice = payload.containsKey("minPrice") && payload.get("minPrice") != null
                    ? JsonUtils.requireLong(payload, "minPrice")
                    : null;
            Long maxPrice = payload.containsKey("maxPrice") && payload.get("maxPrice") != null
                    ? JsonUtils.requireLong(payload, "maxPrice")
                    : null;
            return priceAvl.getSnapshot(maxDepth, minPrice, maxPrice);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getHeapSnapshot(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            int maxNodes = JsonUtils.optionalInt(payload, "maxNodes", 15);
            return stockMinHeap.getSnapshot(maxNodes);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Map<String, Object> getStackSnapshot(Map<String, Object> payload) {
        rwLock.readLock().lock();
        try {
            int limit = JsonUtils.optionalInt(payload, "limit", 15);
            return transactionService.getUndoStack().getSnapshot(limit);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> runBenchmark(Map<String, Object> payload) {
        String operation = JsonUtils.requireString(payload, "operation");
        int iterations = JsonUtils.optionalInt(payload, "iterations", 20);
        boolean warmup = JsonUtils.optionalBoolean(payload, "warmup", true);

        Object rawSizes = payload.get("sizes");
        List<Integer> sizes = new ArrayList<>();
        if (rawSizes instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Long l) {
                    sizes.add(l.intValue());
                } else if (item instanceof Integer i) {
                    sizes.add(i);
                } else {
                    throw new ApiException(400, "Mỗi phần tử trong sizes phải là số nguyên.");
                }
            }
        } else {
            sizes = List.of(100, 1_000, 10_000);
        }

        List<Product> snapshot;
        rwLock.readLock().lock();
        try {
            snapshot = hashTable.values();
        } finally {
            rwLock.readLock().unlock();
        }
        return benchmarkService.run(operation, snapshot, sizes, iterations, warmup);
    }

    public List<Map<String, Object>> getLogs() {
        rwLock.readLock().lock();
        try {
            return new ArrayList<>(operationLogs);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public boolean resetData() {
        rwLock.writeLock().lock();
        try {
            copyFromSample();
            loadFromPaths(workDir.resolve("products.csv"), workDir.resolve("transactions.csv"));
            addLog("info", "System", "Đã khôi phục dữ liệu mẫu ban đầu.");
            return true;
        } catch (IOException ex) {
            throw new ApiException(500, "Không thể khôi phục dữ liệu mẫu: " + ex.getMessage());
        } finally {
            rwLock.writeLock().unlock();
        }
    }
}
