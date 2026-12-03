package stockflow.app;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class console {
    private final StringBuilder output = new StringBuilder();

    private console() { }

    public static void print(String member, Map<String, Object> result) {
        System.out.print(format(member, result));
    }

    public static String format(String member, Map<String, Object> result) {
        console console = new console();
        console.line("============================================================");
        console.line("STOCKFLOW | " + result.get("member"));
        console.line("============================================================");
        console.line("Dữ liệu thử nghiệm riêng; không thay đổi kho đang sử dụng.");
        switch (member) {
            case "m1" -> console.hash(result);
            case "m2" -> console.avl(result);
            case "m3" -> console.transactions(result);
            case "m4" -> console.heap(result);
            default -> throw new IllegalArgumentException("Thành viên không hợp lệ: " + member);
        }
        console.line("");
        console.line("KẾT THÚC DEMO | Số liệu trên lấy từ các cấu trúc Java vừa chạy.");
        console.line("============================================================");
        return console.output.toString();
    }

    private void hash(Map<String, Object> result) {
        step("1. NẠP SẢN PHẨM VÀO BẢNG BĂM");
        line("Số sản phẩm: " + result.get("loadedProducts") + " | Số bucket: " + result.get("tableCapacity"));
        line("Hệ số tải: " + result.get("loadFactor") + " | Số lần rehash: " + result.get("rehashCount"));
        line("Bucket va chạm: " + result.get("collisionBuckets") + " | Chuỗi dài nhất: " + result.get("maxChainLength"));
        step("2. TRA CỨU SKU " + result.get("lookupSku"));
        Map<?, ?> trace = map(result.get("trace"));
        line("Băm SKU -> bucket " + trace.get("bucketIndex") + " -> so sánh " + trace.get("comparisons") + " lần.");
        if (result.get("product") == null) line("Kết quả: không tìm thấy SKU này.");
        else product(map(result.get("product")));
        line("Tra cứu: O(1) trung bình khi phân bố tốt; O(n) xấu nhất.");
        step("3. QUAN SÁT VA CHẠM VÀ REHASH TRÊN BẢNG NHỎ");
        Map<?, ?> rehash = map(result.get("rehashDemo"));
        line("Trước khi thêm sản phẩm thứ 4:");
        buckets(map(rehash.get("beforeRehash")));
        line("Thêm " + map(rehash.get("triggerProduct")).get("sku") + ": tải dự kiến 4/4 = 1 > 0,75.");
        line("Sau khi băm lại vào bảng lớn hơn:");
        buckets(map(rehash.get("afterRehash")));
        line("Giải thích: va chạm dùng chuỗi liên kết; rehash phải phân phối lại khóa.");
        line("Một lần rehash có chi phí O(n), không phải O(1).");
    }

    private void buckets(Map<?, ?> snapshot) {
        line("  Số phần tử: " + snapshot.get("size") + " | Capacity: " + snapshot.get("capacity")
                + " | Hệ số tải: " + snapshot.get("loadFactor"));
        for (Object value : list(snapshot.get("buckets"))) {
            Map<?, ?> bucket = map(value);
            List<?> entries = list(bucket.get("entries"));
            if (entries.isEmpty()) continue;
            StringBuilder chain = new StringBuilder();
            for (Object entry : entries) {
                if (chain.length() > 0) chain.append(" -> ");
                chain.append(map(entry).get("sku"));
            }
            line("  Bucket " + bucket.get("index") + ": " + chain);
        }
    }

    private void avl(Map<String, Object> result) {
        step("1. XÂY CÂY AVL THEO KHÓA (GIÁ, SKU)");
        line("Số nút: " + result.get("totalNodes") + " | Chiều cao: " + result.get("treeHeight"));
        line("Kiểm tra cân bằng AVL: " + yesNo(result.get("isBalanced")));
        Map<?, ?> rotations = map(result.get("rotations"));
        line("Số lần cân bằng: LL=" + rotations.get("LL") + ", RR=" + rotations.get("RR")
                + ", LR=" + rotations.get("LR") + ", RL=" + rotations.get("RL"));
        line("Hai sản phẩm trùng giá vẫn phân biệt bằng SKU.");
        step("2. TÌM SẢN PHẨM TRONG KHOẢNG GIÁ (GỒM HAI ĐẦU MÚT)");
        Map<?, ?> range = map(result.get("queryRange"));
        line("Khoảng tìm: " + money(range.get("minPrice")) + " đến " + money(range.get("maxPrice")));
        for (Object value : list(result.get("matchedProducts"))) product(map(value));
        line("Tìm thấy " + result.get("matchedCount") + " sản phẩm; đã thăm " + result.get("visitedNodes") + " nút.");
        step("3. GIẢI THÍCH KẾT QUẢ");
        line("Kết quả tăng dần theo (giá, SKU); nhánh ngoài khoảng được cắt tỉa.");
        line("Tìm khoảng: O(log n + k), n là số nút, k là số sản phẩm trả về.");
        line("Kiểm tra đồng bộ Hash / AVL / Heap: " + yesNo(map(result.get("consistency")).get("consistent")));
    }

    private void transactions(Map<String, Object> result) {
        step("1. TRẠNG THÁI BAN ĐẦU");
        product(map(result.get("initialProduct")));
        line("Stack rỗng; chưa có giao dịch và doanh thu.");
        step("2. NHẬP HÀNG (IN) -> PUSH VÀO STACK");
        transaction(map(result.get("recordedIn")));
        stack(map(result.get("stackAfterIn")));
        line("Nhập hàng không được tính là doanh thu bán hàng.");
        step("3. XUẤT BÁN (OUT) -> PUSH VÀO STACK");
        transaction(map(result.get("recordedOutBeforeUndo")));
        stack(map(result.get("stackBeforeUndo")));
        line("Doanh thu trước Undo: " + money(map(result.get("revenueBeforeUndo")).get("totalRevenue")));
        step("4. THỬ XUẤT VƯỢT TỒN KHO");
        Map<?, ?> rejected = map(result.get("rejectedStockOut"));
        line("Yêu cầu xuất " + rejected.get("requestedQuantity") + ", hiện có " + rejected.get("stockBefore") + ".");
        line("Bị từ chối (mã " + rejected.get("statusCode") + "): " + rejected.get("message"));
        line("Tồn kho: " + rejected.get("stockBefore") + " -> " + rejected.get("stockAfter")
                + " | Số dòng lịch sử: " + rejected.get("historyBefore") + " -> " + rejected.get("historyAfter"));
        line("Số phần tử Stack: " + rejected.get("stackBefore") + " -> " + rejected.get("stackAfter"));
        if (result.get("undoneTransaction") != null) {
            step("5. UNDO GIAO DỊCH MỚI NHẤT -> POP KHỎI STACK");
            Map<?, ?> undone = map(result.get("undoneTransaction"));
            line("Hoàn tác " + undone.get("id") + ": trả lại " + undone.get("quantity") + " sản phẩm đã xuất.");
            line("Tồn kho: " + undone.get("stockAfter") + " -> " + map(result.get("finalProduct")).get("stock"));
            stack(map(result.get("stackSnapshot")));
        } else {
            step("5. BỎ QUA UNDO THEO ĐẦU VÀO undo=false");
            stack(map(result.get("stackSnapshot")));
        }
        line("Doanh thu sau bước này: " + money(map(result.get("revenueAfterUndo")).get("totalRevenue")));
        step("6. ĐỐI CHIẾU LỊCH SỬ CUỐI CÙNG");
        for (Object value : list(result.get("history"))) {
            Map<?, ?> tx = map(value);
            line(tx.get("id") + " | " + type(tx.get("type")) + " " + tx.get("quantity")
                    + " | " + status(tx.get("status")));
        }
        line("LIFO = vào sau, ra trước: khi Undo, giao dịch xuất phải được hoàn tác trước giao dịch nhập.");
        line("Undo giữ dòng lịch sử, đánh dấu UNDONE; báo cáo bỏ qua dòng này.");
        line("Doanh thu chỉ cộng OUT + ACTIVE theo đơn giá lúc bán; không phải lợi nhuận.");
        line("push/pop/peek: O(1); cập nhật Heap và lưu CSV có chi phí riêng.");
        line("Demo này chạy trong RAM; kiểm thử tích hợp mới kiểm tra lưu CSV và khởi động lại.");
    }

    private void transaction(Map<?, ?> tx) {
        line(tx.get("id") + " | " + type(tx.get("type")) + " " + tx.get("quantity") + " sản phẩm");
        line("Tồn kho: " + tx.get("stockBefore") + " -> " + tx.get("stockAfter"));
        line("Giá trị giao dịch: " + tx.get("quantity") + " x " + money(tx.get("unitPrice"))
                + " = " + money(tx.get("totalAmount")));
    }

    private void stack(Map<?, ?> snapshot) {
        line("Stack từ đỉnh xuống đáy (" + snapshot.get("size") + " phần tử):");
        for (Object value : list(snapshot.get("items"))) {
            Map<?, ?> tx = map(value);
            line("  " + (Boolean.TRUE.equals(tx.get("isTop")) ? "TOP -> " : "       ")
                    + tx.get("id") + " | " + type(tx.get("type")) + " " + tx.get("quantity"));
        }
    }

    private void heap(Map<String, Object> result) {
        step("1. XÂY MIN HEAP THEO (TỒN KHO, SKU)");
        line("Số sản phẩm: " + result.get("heapSizeBeforeTopK") + " | Heap hợp lệ: " + yesNo(result.get("heapValid")));
        step("2. LẤY CÁC SẢN PHẨM TỒN ÍT NHẤT");
        line("K yêu cầu: " + result.get("topKRequested") + " | Số trả về: " + list(result.get("topLowestStock")).size());
        for (Object value : list(result.get("topLowestStock"))) product(map(value));
        line("Kích thước Heap gốc: " + result.get("heapSizeBeforeTopK") + " -> " + result.get("heapSizeAfterTopK"));
        line("Top K dùng Heap phụ chứa chỉ số ứng viên, giữ nguyên Heap gốc.");
        step("3. SO SÁNH VỚI CẢNH BÁO THEO NGƯỠNG RIÊNG");
        Map<?, ?> alerts = map(result.get("thresholdAlerts"));
        line("Hết hàng: " + alerts.get("outOfStockCount") + " | Tồn thấp còn hàng: " + alerts.get("lowStockCount"));
        for (Object value : list(alerts.get("alerts"))) product(map(value));
        line("Top K xếp theo tồn kho tuyệt đối; cảnh báo so tồn kho với reorderLevel từng sản phẩm.");
        line("Ví dụ HP-04 còn 4, ngưỡng 3: không cảnh báo dù có thể nằm trong Top K.");
        line("Top K dùng Heap phụ: O(k log(k + 1)) thời gian, O(k) bộ nhớ; cập nhật Heap: O(log n).");
    }

    private void product(Map<?, ?> product) {
        line("  " + product.get("sku") + " | " + product.get("name"));
        line("    Giá: " + money(product.get("price")) + " | Tồn: " + product.get("stock")
                + " | Ngưỡng nhập lại: " + product.get("reorderLevel"));
    }

    private static String money(Object value) { return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(value) + " đ"; }
    private static String yesNo(Object value) { return Boolean.TRUE.equals(value) ? "ĐẠT" : "KHÔNG ĐẠT"; }
    private static String type(Object value) { return "IN".equals(value) ? "NHẬP" : "XUẤT"; }
    private static String status(Object value) { return "UNDONE".equals(value) ? "Đã hoàn tác (UNDONE)" : "Có hiệu lực (ACTIVE)"; }
    private static Map<?, ?> map(Object value) { return (Map<?, ?>) value; }
    private static List<?> list(Object value) { return (List<?>) value; }
    private void line(String text) { output.append(text).append(System.lineSeparator()); }
    private void step(String text) { line(""); line(text); line("------------------------------------------------------------"); }
}
