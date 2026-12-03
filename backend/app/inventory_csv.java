package stockflow.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.members.m1.products;
import stockflow.members.m3.transactions;
import stockflow.shared.api_error;
import stockflow.shared.product;
import stockflow.shared.transaction;

// M1 kiểm CSV sản phẩm; M3 kiểm giao dịch/phục hồi; M4 kiểm nạp khi khởi động.
// Nạp/lưu CSV và nhật ký; gọi khi đã giữ khóa của inventory.
public class inventory_csv {
    private final inventory s;
    inventory_csv(inventory s) { this.s = s; }

    void initializeData() {
        try {
            Files.createDirectories(s.workDir);
            Path localProducts = s.workDir.resolve("products.csv");
            Path localTransactions = s.workDir.resolve("transactions.csv");

            if (!Files.exists(localProducts)) {
                copyFromSample();
            }
            loadFromPaths(localProducts, localTransactions);
            addLog("info", "inventory",
                    "Khởi động StockFlow thành công: " + s.hashTable.size() + " sản phẩm, "
                            + s.transactionService.getAllHistory().size() + " giao dịch.");
        } catch (IOException ex) {
            throw new RuntimeException("Không thể khởi tạo dữ liệu StockFlow: " + ex.getMessage(), ex);
        }
    }

    void copyFromSample() throws IOException {
        Files.createDirectories(s.workDir);
        Path sampleProducts = s.sampleDir.resolve("products.csv");
        Path sampleTransactions = s.sampleDir.resolve("transactions.csv");
        if (!Files.exists(sampleProducts)) {
            throw new IOException("Không tìm thấy dữ liệu mẫu: " + sampleProducts.toAbsolutePath());
        }
        Files.copy(sampleProducts, s.workDir.resolve("products.csv"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        if (Files.exists(sampleTransactions)) {
            Files.copy(sampleTransactions, s.workDir.resolve("transactions.csv"),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    void loadFromPaths(Path productsPath, Path transactionsPath) throws IOException {
        List<product> loadedProducts = s.productStorage.load(productsPath);
        List<transaction> loadedTransactions = Files.exists(transactionsPath)
                ? s.transactionStorage.load(transactionsPath)
                : List.of();
        s.hashTable.clear();
        s.priceAvl.clear();
        s.stockMinHeap.clear();

        for (product p : loadedProducts) {
            s.hashTable.put(p);
            s.priceAvl.insert(p);
            s.stockMinHeap.insert(p);
        }
        s.transactionService.loadHistory(loadedTransactions);
        s.lab.resetHashSandboxUnlocked();
        s.lastLoadAt = LocalDateTime.now().format(inventory.ISO_FORMAT);
    }

    void persistAll() throws IOException {
        Path products = s.workDir.resolve("products.csv");
        Path transactions = s.workDir.resolve("transactions.csv");
        Path nextProducts = s.workDir.resolve("products.next.csv");
        Path nextTransactions = s.workDir.resolve("transactions.next.csv");
        // Prepare both files before replacing either live CSV. Keep the previous product
        // file so a failure replacing the second file does not leave stock ahead of history.
        byte[] previousProducts = Files.readAllBytes(products);
        boolean productsReplaced = false;
        try {
            s.productStorage.save(nextProducts, s.hashTable.values());
            s.transactionStorage.save(nextTransactions, s.transactionService.getAllHistory());
            Files.move(nextProducts, products, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            productsReplaced = true;
            Files.move(nextTransactions, transactions, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            if (productsReplaced) {
                try {
                    Files.write(nextProducts, previousProducts);
                    Files.move(nextProducts, products, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
            }
            throw ex;
        } finally {
            // Cleanup must not turn a successfully saved transaction into a failed response.
            try { Files.deleteIfExists(nextProducts); } catch (IOException ignored) { }
            try { Files.deleteIfExists(nextTransactions); } catch (IOException ignored) { }
        }
    }

    void persistProductsOnly() throws IOException {
        s.productStorage.save(s.workDir.resolve("products.csv"), s.hashTable.values());
    }

    void addLog(String level, String source, String message) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", "LOG-" + (s.logCounter++));
        entry.put("at", LocalDateTime.now().format(inventory.ISO_FORMAT));
        entry.put("level", level);
        entry.put("source", source);
        entry.put("message", message);
        s.operationLogs.add(0, entry);
        if (s.operationLogs.size() > 100) {
            s.operationLogs.remove(s.operationLogs.size() - 1);
        }
    }

    boolean resetData() {
        try {
            copyFromSample();
            loadFromPaths(s.workDir.resolve("products.csv"), s.workDir.resolve("transactions.csv"));
            addLog("info", "System", "Đã khôi phục dữ liệu mẫu ban đầu.");
            return true;
        } catch (IOException ex) {
            throw new api_error(500, "Không thể khôi phục dữ liệu mẫu: " + ex.getMessage());
        }
    }
}
