# M3 — Lê Quang Huy (25110211)

## Vai trò

Phụ trách **Inventory Transactions, Undo Stack & Revenue Reports** (F04, F05, F07, F08): thiết kế mô hình `Transaction`, xử lý nghiệp vụ Nhập/Xuất kho, lưu lịch sử CSV, tự cài đặt `TransactionStack` hỗ trợ hoàn tác (Undo) và thống kê doanh thu theo ngày/tháng.

## Các file phụ trách

- [Transaction.java](../../shared/Transaction.java) — Mô hình giao dịch lưu snapshot tên, đơn giá và tồn kho trước/sau.
- [TransactionStack.java](TransactionStack.java) — Ngăn xếp LIFO danh sách liên kết đơn tự cài đặt (không dùng `java.util.Stack` hay `ArrayDeque`).
- [TransactionCsvStorage.java](TransactionCsvStorage.java) — Đọc/ghi `transactions.csv` chuẩn UTF-8 an toàn.
- [TransactionService.java](TransactionService.java) — Nghiệp vụ `IN`, `OUT`, kiểm tra tồn kho, kiểm tra tràn số, thực thi Undo và tái tạo Stack khi khởi động lại.
- [RevenueService.java](RevenueService.java) — Thống kê doanh thu theo ngày/tháng, tổng số lượng nhập/xuất, tổng giá trị tồn kho.
- [M3Demo.java](M3Demo.java) và [M3Test.java](M3Test.java).
- Giao diện liên quan: [transactions.tsx](../../../frontend/src/routes/transactions.tsx) và [reports.tsx](../../../frontend/src/routes/reports.tsx).

## Cấu trúc dữ liệu & Quy tắc nghiệp vụ

- **TransactionStack:** Danh sách liên kết đơn trỏ ở `top`. Giao dịch thành công sẽ được `push()`; khi khởi động lại hệ thống, Stack được tái tạo từ các giao dịch `ACTIVE` trong `transactions.csv`.
- **An toàn Undo:**
  - Chỉ hoàn tác giao dịch ở đỉnh Stack (`ACTIVE`); không cho Undo một giao dịch hai lần.
  - Nếu sản phẩm đã bị xóa hoặc Undo giao dịch `IN` khiến tồn kho âm → từ chối (HTTP 409) và giữ nguyên Stack.
  - Khi Undo thành công, cập nhật trạng thái giao dịch sang `UNDONE` (giữ nguyên dấu vết lịch sử) rồi mới `pop()`.
- **Doanh thu:** Chỉ tính giao dịch `OUT` ở trạng thái `ACTIVE`, dùng `totalAmount` snapshot tại thời điểm bán (không dùng giá hiện tại, không tính `IN`, không tính `UNDONE`). Phân biệt rõ **doanh thu** với **lợi nhuận**.

## Độ phức tạp

| Thao tác | Thời gian | Ghi chú |
| --- | --- | --- |
| `Stack.push / pop / peek` | $O(1)$ | Danh sách liên kết đơn ở đỉnh |
| `recordStockIn / Out` | $O(1)$ | Chưa gồm cập nhật Min Heap $O(\log n)$ và ghi CSV |
| `undoLatest` | $O(1)$ | Chưa gồm tra cứu SKU $O(1)$, cập nhật Heap $O(\log n)$ |
| `buildDaily / MonthlyReport` | $O(t d + p + d \log d)$ | `t` giao dịch, `p` sản phẩm, `d` kỳ báo cáo; tìm kỳ bằng duyệt tuyến tính |

## Cách chạy Demo & Test

```powershell
# Chạy demo M3 qua npm
npm run demo -- m3

# Chạy trực tiếp unit test của M3 (sau khi build)
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend\build\classes stockflow.members.m3.M3Test
```

## Điểm cần nắm khi vấn đáp

1. Vì sao phải lưu snapshot `unitPrice` và `productName` trong `Transaction` thay vì lấy từ `Product` hiện tại?
2. Tại sao Undo chỉ đánh dấu `UNDONE` thay vì xóa hẳn dòng giao dịch khỏi lịch sử?
3. Trong trường hợp nào Undo bị từ chối? Tại sao chỉ `pop()` sau khi mọi kiểm tra đều hợp lệ?
4. Doanh thu trong hệ thống khác gì với lợi nhuận?
