package stockflow.shared;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Deterministic dataset generator for StockFlow:
 * 1. Generates synthetic product datasets for benchmarks (100 to 100,000+ items).
 * 2. Converts legacy product CSV into StockFlow sample CSV with deterministic VND prices,
 *    reorder levels, and realistic simulated transaction history.
 */
public final class DataGenerator {
    // Danh mục khớp với từng tên hàng; toàn bộ là dữ liệu mô phỏng.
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

    private DataGenerator() {}

    /**
     * Generates a deterministic synthetic list of products for benchmarking.
     */
    public static List<Product> generateSyntheticProducts(int count, long seed) {
        Random random = new Random(seed);
        List<Product> list = new ArrayList<>(count);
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
            list.add(new Product(sku, name, category, price, stock, reorderLevel, ts, ts));
        }
        return list;
    }

    /**
     * Deterministic simulated VND price based on category and SKU hash (clearly marked simulated).
     */
    public static long deriveSimulatedPriceVnd(String sku, String category) {
        long hash = 1469598103934665603L;
        for (int i = 0; i < sku.length(); i++) {
            hash ^= sku.charAt(i);
            hash *= 1099511628211L;
        }
        long positive = hash & 0x7FFFFFFFFFFFFFFFL;
        long minVnd;
        long maxVnd;
        String cat = category == null ? "" : category.trim().toLowerCase();
        if (cat.contains("electronic")) {
            minVnd = 250_000L;
            maxVnd = 12_500_000L;
        } else if (cat.contains("home")) {
            minVnd = 120_000L;
            maxVnd = 4_800_000L;
        } else if (cat.contains("sport")) {
            minVnd = 95_000L;
            maxVnd = 3_500_000L;
        } else if (cat.contains("clothing")) {
            minVnd = 150_000L;
            maxVnd = 2_400_000L;
        } else if (cat.contains("health")) {
            minVnd = 80_000L;
            maxVnd = 2_900_000L;
        } else {
            minVnd = 60_000L;
            maxVnd = 2_000_000L;
        }
        long steps = (maxVnd - minVnd) / 5_000L;
        return minVnd + (positive % (steps + 1)) * 5_000L;
    }

    /**
     * Deterministic simulated reorder level so low-stock alerts are meaningful for demos.
     */
    public static int deriveSimulatedReorderLevel(String sku, int stock) {
        int h = Math.abs(sku.hashCode());
        int base = 15 + (h % 45); // 15..59
        // Keep ~6% of products below reorder level naturally, without artificial distortion
        if (stock == 0) {
            return 20;
        }
        if (stock <= 60) {
            return Math.max(base, 25);
        }
        return base;
    }

    /**
     * One-time converter invoked via CLI to produce backend/data/sample/products.csv,
     * transactions.csv, and backend/data/sample/demo-small/.
     */
    public static void main(String[] args) throws IOException {
        if (args.length == 2 && "--vietnamese".equals(args[0])) {
            Path output = Path.of(args[1]);
            generateVietnameseDataset(output, 10_000, 120);
            generateVietnameseDataset(output.resolve("demo-small"), 24, 16);
            System.out.println("Đã tạo dữ liệu mô phỏng tiếng Việt tại " + output);
            return;
        }
        if (args.length < 2) {
            System.err.println("Usage: DataGenerator <legacy-san-pham.csv> <sample-output-dir>");
            System.exit(1);
        }
        Path sourceCsv = Path.of(args[0]);
        Path outputDir = Path.of(args[1]);
        Files.createDirectories(outputDir);

        List<List<String>> rawRows = CsvUtils.readAll(sourceCsv);
        if (rawRows.size() < 2) {
            throw new IOException("Source CSV has no data rows: " + sourceCsv);
        }

        List<Product> products = new ArrayList<>(rawRows.size() - 1);
        Random rng = new Random(20260909L); // Fixed seed for reproducibility

        // Legacy schema: id, sku, name, category, stock, reorder_level, created_at, updated_at, source_product_id
        for (int i = 1; i < rawRows.size(); i++) {
            List<String> r = rawRows.get(i);
            if (r.size() < 8) {
                continue;
            }
            String sku = r.get(1).trim();
            String name = r.get(2).trim();
            String category = r.get(3).trim();
            int stock = Integer.parseInt(r.get(4).trim());
            // Make a handful of deterministic items out-of-stock (stock=0) and low-stock for alerts demo
            if (i % 400 == 0) {
                stock = 0;
            } else if (i % 55 == 0 && stock > 18) {
                stock = 3 + (i % 14);
            }
            long price = deriveSimulatedPriceVnd(sku, category);
            int reorderLevel = deriveSimulatedReorderLevel(sku, stock);
            String createdAt = normalizeIso(r.get(6).trim());
            String updatedAt = normalizeIso(r.get(7).trim());
            products.add(new Product(sku, name, category, price, stock, reorderLevel, createdAt, updatedAt));
        }

        // Generate 120 simulated historical IN/OUT transactions spanning recent months/days
        // Consistent with the final stock values in products.csv (we simulate transactions around products)
        List<Transaction> transactions = buildSimulatedTransactions(products, 120, rng);

        writeProductsCsv(outputDir.resolve("products.csv"), products);
        writeTransactionsCsv(outputDir.resolve("transactions.csv"), transactions);

        // Also build demo-small/ with 24 products and 16 transactions
        Path smallDir = outputDir.resolve("demo-small");
        Files.createDirectories(smallDir);
        List<Product> smallProducts = new ArrayList<>();
        int count = Math.min(24, products.size());
        for (int i = 0; i < count; i++) {
            Product p = products.get(i).copy();
            if (i == 2) {
                p.setStock(0);
                p.setReorderLevel(15);
            } else if (i == 5 || i == 9) {
                p.setStock(6);
                p.setReorderLevel(20);
            }
            smallProducts.add(p);
        }
        List<Transaction> smallTransactions = buildSimulatedTransactions(smallProducts, 16, new Random(20260910L));
        writeProductsCsv(smallDir.resolve("products.csv"), smallProducts);
        writeTransactionsCsv(smallDir.resolve("transactions.csv"), smallTransactions);

        System.out.println("Generated " + products.size() + " sample products and "
                + transactions.size() + " simulated transactions in " + outputDir);
    }

    /** Tạo cặp CSV nhất quán, seed cố định; chỉ gọi khi muốn tạo bộ mẫu mới. */
    public static void generateVietnameseDataset(Path output, int count, int transactionCount) throws IOException {
        Files.createDirectories(output);
        List<Product> products = generateSyntheticProducts(count, 20260909L);
        // Giữ các tình huống hết hàng, sắp hết hàng rõ ràng trong bộ demo nhỏ.
        if (count >= 10) {
            products.get(2).setStock(0);
            products.get(5).setStock(6);
            products.get(5).setReorderLevel(20);
            products.get(9).setStock(4);
            products.get(9).setReorderLevel(15);
        }
        List<Transaction> transactions = buildSimulatedTransactions(products, transactionCount, new Random(20260910L));
        writeProductsCsv(output.resolve("products.csv"), products);
        writeTransactionsCsv(output.resolve("transactions.csv"), transactions);
    }

    /** Tái tạo bộ mẫu mặc định sau khi clone; không ghi đè CSV đã có. */
    public static void ensureDefaultSamples() throws IOException {
        Path sample = Path.of("backend/data/sample");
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

    private static List<Transaction> buildSimulatedTransactions(List<Product> products, int count, Random rng) {
        List<Transaction> txs = new ArrayList<>(count);
        // Track running stock backward or forward cleanly: start from current stock, build consistent timeline
        int pool = Math.min(products.size(), 80);
        LocalDateTime baseTime = LocalDateTime.of(2026, 2, 10, 8, 30, 0);
        int txNum = 1;
        for (int i = 0; i < count; i++) {
            Product p = products.get(rng.nextInt(pool));
            boolean isOut = rng.nextInt(100) < 62; // ~62% sales (OUT), ~38% restocks (IN)
            int qty = 1 + rng.nextInt(8);
            if (isOut && p.getStock() < qty) {
                isOut = false;
            }
            TransactionType type = isOut ? TransactionType.OUT : TransactionType.IN;
            int stockBefore = p.getStock();
            int stockAfter = isOut ? stockBefore - qty : stockBefore + qty;
            p.setStock(stockAfter);
            LocalDateTime txTime = baseTime.plusHours(i * 19L + rng.nextInt(6));
            String ts = txTime.format(ISO_FORMAT);
            p.setUpdatedAt(ts);
            long total = Math.multiplyExact(p.getPrice(), (long) qty);
            String note = isOut ? "Xuất bán lẻ (dữ liệu mô phỏng)" : "Nhập bổ sung kho (dữ liệu mô phỏng)";
            txs.add(new Transaction(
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
                    TransactionStatus.ACTIVE));
        }
        return txs;
    }

    private static String normalizeIso(String raw) {
        int dot = raw.indexOf('.');
        return dot > 0 ? raw.substring(0, dot) : raw;
    }

    private static void writeProductsCsv(Path path, List<Product> products) throws IOException {
        List<String> headers = List.of(
                "sku", "name", "category", "price", "stock", "reorderLevel", "createdAt", "updatedAt");
        List<List<String>> rows = new ArrayList<>(products.size());
        for (Product p : products) {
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
        CsvUtils.writeAllAtomically(path, headers, rows);
    }

    private static void writeTransactionsCsv(Path path, List<Transaction> transactions) throws IOException {
        List<String> headers = List.of(
                "id", "sku", "productName", "type", "quantity", "unitPrice",
                "totalAmount", "stockBefore", "stockAfter", "createdAt", "note", "status");
        List<List<String>> rows = new ArrayList<>(transactions.size());
        for (Transaction t : transactions) {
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
        CsvUtils.writeAllAtomically(path, headers, rows);
    }
}
