package stockflow.tests;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import stockflow.members.m1.ProductCsvStorage;
import stockflow.members.m3.TransactionCsvStorage;
import stockflow.shared.DataGenerator;
import stockflow.shared.Product;
import stockflow.shared.Transaction;
import stockflow.shared.TransactionType;

/** Kiểm tra dữ liệu tiếng Việt tái lập được và tồn kho khớp lịch sử. */
public final class DataGeneratorTest {
    private DataGeneratorTest() {}

    public static int runAll() throws Exception {
        Path work = Files.createTempDirectory("stockflow-vietnamese-");
        try {
            DataGenerator.generateVietnameseDataset(work, 24, 16);
            String productsCsv = Files.readString(work.resolve("products.csv"));
            String transactionsCsv = Files.readString(work.resolve("transactions.csv"));
            DataGenerator.generateVietnameseDataset(work, 24, 16);
            require(productsCsv.equals(Files.readString(work.resolve("products.csv"))), "Cùng seed sinh cùng sản phẩm");
            require(transactionsCsv.equals(Files.readString(work.resolve("transactions.csv"))), "Cùng seed sinh cùng giao dịch");

            List<Product> products = new ProductCsvStorage().load(work.resolve("products.csv"));
            List<Transaction> transactions = new TransactionCsvStorage().load(work.resolve("transactions.csv"));
            require(products.size() == 24 && transactions.size() == 16, "Đúng kích thước bộ demo");
            require(products.get(0).getName().contains("Chuột không dây"), "Đọc đúng tên tiếng Việt UTF-8");
            require(products.get(0).getCategory().equals("Điện tử"), "Danh mục đúng với tên hàng");
            // Duyệt ngược lịch sử từ tồn cuối. Mỗi giao dịch phải nối tiếp tồn của giao dịch trước.
            for (int i = transactions.size() - 1; i >= 0; i--) {
                Transaction tx = transactions.get(i);
                Product product = products.stream().filter(p -> p.getSku().equals(tx.getSku())).findFirst().orElseThrow();
                require(product.getStock() == tx.getStockAfter(), "Tồn cuối khớp lịch sử " + tx.getId());
                int delta = tx.getType() == TransactionType.IN ? tx.getQuantity() : -tx.getQuantity();
                require(tx.getStockAfter() == tx.getStockBefore() + delta && tx.getStockAfter() >= 0, "Không tồn âm");
                require(tx.getTotalAmount() == Math.multiplyExact(tx.getUnitPrice(), (long) tx.getQuantity()), "Tiền snapshot đúng");
                require(tx.getProductName().equals(product.getName()), "Snapshot tên tiếng Việt đúng");
                product.setStock(tx.getStockBefore());
            }
            return 1;
        } finally {
            Files.deleteIfExists(work.resolve("products.csv"));
            Files.deleteIfExists(work.resolve("transactions.csv"));
            Files.deleteIfExists(work);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
