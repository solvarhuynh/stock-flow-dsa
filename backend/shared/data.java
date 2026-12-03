package stockflow.shared;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Sinh bộ mẫu tiếng Việt tất định cho demo và benchmark.
public class data {
    private static final String[] CATEGORIES = {
        "Điện tử", "Điện tử", "Gia dụng", "Điện tử",
        "Gia dụng", "Thể thao", "Điện tử", "Thời trang",
        "Phụ kiện", "Điện tử", "Gia dụng", "Gia dụng",
        "Gia dụng", "Văn phòng", "Sức khỏe", "Điện tử"
    };

    private static final String[] BASE_NAMES = {
        "Chuột không dây", "Bàn phím cơ", "Đèn bàn LED", "Bộ chia USB-C",
        "Bộ ga giường cotton", "Thảm tập yoga", "Pin sạc dự phòng 20.000 mAh", "Giày chạy bộ",
        "Dây đồng hồ thông minh", "Loa Bluetooth", "Máy xay cà phê", "Lõi lọc không khí",
        "Bình nước inox", "Đệm ghế văn phòng", "Nhiệt kế điện tử", "Tai nghe chống ồn"
    };

    private static final int[] BASE_PRICE_STEPS = {50, 170, 60, 90, 140, 70, 110, 200, 30, 180, 250, 100, 40, 65, 45, 220};

    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private data() {}

    public static List<product> generateSyntheticProducts(int count, long seed) {
        Random random = new Random(seed);
        List<product> list = new ArrayList<>(count);
        String ts = "2026-01-15T09:00:00";
        for (int i = 1; i <= count; i++) {
            String sku = String.format("SF-%06d", i);
            String category = CATEGORIES[(i - 1) % CATEGORIES.length];
            String name = BASE_NAMES[(i - 1) % BASE_NAMES.length] + " · Mẫu " + i;
            // Giá mô phỏng theo loại hàng, dao động quanh mức cơ sở (bước 5.000 VND).
            int baseSteps = BASE_PRICE_STEPS[(i - 1) % BASE_PRICE_STEPS.length];
            long price = (baseSteps + random.nextInt(baseSteps / 2 + 1)) * 5_000L;
            int stock;
            int roll = random.nextInt(100);
            if (roll < 2) {
                stock = 0; // ~2% out of stock
            } else if (roll < 12) {
                stock = 1 + random.nextInt(15); // ~10% low stock
            } else {
                stock = 20 + random.nextInt(980);
            }
            int reorderLevel = 10 + random.nextInt(30);
            list.add(new product(sku, name, category, price, stock, reorderLevel, ts, ts));
        }
        return list;
    }

    public static void generateVietnameseDataset(Path output, int count, int transactionCount) throws IOException {
        Files.createDirectories(output);
        List<product> products = generateSyntheticProducts(count, 20260909L);
        // Giữ các tình huống hết hàng, sắp hết hàng rõ ràng trong bộ demo nhỏ.
        if (count >= 10) {
            products.get(2).setStock(0);
            products.get(5).setStock(6);
            products.get(5).setReorderLevel(20);
            products.get(9).setStock(4);
            products.get(9).setReorderLevel(15);
        }
        List<transaction> transactions = buildSimulatedTransactions(products, transactionCount, new Random(20260910L));
        writeProductsCsv(output.resolve("products.csv"), products);
        writeTransactionsCsv(output.resolve("transactions.csv"), transactions);
    }

    public static void ensureDefaultSamples() throws IOException {
        Path sample = Path.of("data/sample");
        ensureDataset(sample, 10_000, 120);
        ensureDataset(sample.resolve("demo-small"), 24, 16);
    }

    private static void ensureDataset(Path output, int count, int transactionCount) throws IOException {
        boolean products = Files.exists(output.resolve("products.csv"));
        boolean transactions = Files.exists(output.resolve("transactions.csv"));
        if (!products && !transactions) {
            generateVietnameseDataset(output, count, transactionCount);
        } else if (!products) {
            throw new IOException("Thiếu products.csv trong bộ dữ liệu đã có: " + output);
        }
    }

    private static List<transaction> buildSimulatedTransactions(List<product> products, int count, Random rng) {
        List<transaction> txs = new ArrayList<>(count);
        // Track running stock backward or forward cleanly: start from current stock, build consistent timeline
        int pool = Math.min(products.size(), 80);
        LocalDateTime baseTime = LocalDateTime.of(2026, 2, 10, 8, 30, 0);
        int txNum = 1;
        for (int i = 0; i < count; i++) {
            product p = products.get(rng.nextInt(pool));
            boolean isOut = rng.nextInt(100) < 62; // ~62% sales (OUT), ~38% restocks (IN)
            int qty = 1 + rng.nextInt(8);
            if (isOut && p.getStock() < qty) {
                isOut = false;
            }
            transaction_type type = isOut ? transaction_type.OUT : transaction_type.IN;
            int stockBefore = p.getStock();
            int stockAfter = isOut ? stockBefore - qty : stockBefore + qty;
            p.setStock(stockAfter);
            LocalDateTime txTime = baseTime.plusHours(i * 19L + rng.nextInt(6));
            String ts = txTime.format(ISO_FORMAT);
            p.setUpdatedAt(ts);
            long total = Math.multiplyExact(p.getPrice(), (long) qty);
            String note = isOut ? "Xuất bán lẻ (dữ liệu mô phỏng)" : "Nhập bổ sung kho (dữ liệu mô phỏng)";
            txs.add(new transaction(
                    String.format("TXN-%06d", txNum++),
                    p.getSku(),
                    p.getName(),
                    type,
                    qty,
                    p.getPrice(),
                    total,
                    stockBefore,
                    stockAfter,
                    ts,
                    note,
                    transaction_status.ACTIVE));
        }
        return txs;
    }

    private static void writeProductsCsv(Path path, List<product> products) throws IOException {
        List<String> headers = List.of(
                "sku", "name", "category", "price", "stock", "reorderLevel", "createdAt", "updatedAt");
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
        csv_utils.writeAllAtomically(path, headers, rows);
    }

    private static void writeTransactionsCsv(Path path, List<transaction> transactions) throws IOException {
        List<String> headers = List.of(
                "id", "sku", "productName", "type", "quantity", "unitPrice",
                "totalAmount", "stockBefore", "stockAfter", "createdAt", "note", "status");
        List<List<String>> rows = new ArrayList<>(transactions.size());
        for (transaction t : transactions) {
            rows.add(List.of(
                    t.getId(),
                    t.getSku(),
                    t.getProductName(),
                    t.getType().name(),
                    String.valueOf(t.getQuantity()),
                    String.valueOf(t.getUnitPrice()),
                    String.valueOf(t.getTotalAmount()),
                    String.valueOf(t.getStockBefore()),
                    String.valueOf(t.getStockAfter()),
                    t.getCreatedAt(),
                    t.getNote(),
                    t.getStatus().name()));
        }
        csv_utils.writeAllAtomically(path, headers, rows);
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2 || !"--vietnamese".equals(args[0])) {
            throw new IllegalArgumentException("Cách chạy: data --vietnamese <thư mục xuất>");
        }
        Path output = Path.of(args[1]);
        generateVietnameseDataset(output, 10_000, 120);
        generateVietnameseDataset(output.resolve("demo-small"), 24, 16);
        System.out.println("Đã tạo dữ liệu mô phỏng tiếng Việt tại " + output);
    }
}
