# M3 · Giao dịch, Stack và doanh thu

**Lê Quang Huy · 25110211**

Phụ trách **R04, R05, A01, A02**: nhập/xuất, lịch sử CSV, Undo và doanh thu. Các chức năng cùng dùng lịch sử giao dịch nên giữ trong một module.

## Đọc file nào?

Đọc **demo → stack → transactions → revenue**.

- [demo.java](demo.java): nhập 15, xuất 6, thử xuất vượt tồn, sau đó Undo.
- [stack.java](stack.java): ngăn xếp liên kết tự viết, `push`, `peek`, `pop` theo LIFO.
- [transactions.java](transactions.java): nhập/xuất/Undo, giữ lịch sử, dựng lại Stack; lớp `csv` cuối file đọc/ghi giao dịch.
- [revenue.java](revenue.java): doanh thu tổng hợp, theo ngày/tháng từ các lần xuất còn hiệu lực.
- [m3_test.java](../../tests/m3_test.java): 7 kiểm thử về LIFO, tồn kho, từ chối sai, Undo, doanh thu và demo.

Phối hợp: M3 phụ trách nhập/xuất/Undo trong [actions.java](../../app/actions.java), lưu/khôi phục giao dịch cùng nhóm trong [inventory_csv.java](../../app/inventory_csv.java), các trang [giao dịch](../../../frontend/src/routes/transactions.tsx) và [báo cáo](../../../frontend/src/routes/reports.tsx).

## Chạy thử

Chạy tại thư mục gốc repository:

```powershell
npm run demo -- m3
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend/build/classes stockflow.tests.m3_test
```

Demo in từng bước bằng tiếng Việt và chạy trong RAM. Thêm `--json` khi cần dữ liệu thô. Lưu bền vững được kiểm tra qua web và kiểm thử tích hợp.

## Trình bày trong 2 phút

Đọc theo **tồn kho → Stack → doanh thu**, không đọc các trường JSON.

1. **Ban đầu (15 giây):** bàn phím có **20 cái**, đơn giá **950.000đ**; Stack rỗng.
2. **Nhập (25 giây):** nhập **15** → tồn **35**. Giao dịch nhập lên đỉnh Stack; doanh thu vẫn **0đ**.
3. **Xuất (25 giây):** xuất **6** → tồn **29**, doanh thu **5.700.000đ**. Giao dịch xuất nằm trên giao dịch nhập.
4. **Chặn lỗi (20 giây):** thử xuất **30** khi chỉ có **29** → từ chối **409**. Tồn, số giao dịch và Stack đều giữ nguyên.
5. **Undo (35 giây):** hoàn lại **6** của lần xuất mới nhất → tồn **35**, doanh thu **0đ**. Lịch sử vẫn có 2 dòng, dòng xuất mang `UNDONE`; Stack còn lần nhập.

Khi mở code, tập trung **`recordStockOut`, `undoLatest`, `loadHistory`** và điều kiện tính doanh thu. Demo web nên dùng SKU thử riêng.

## Cần trả lời được

- **Vì sao Stack?** Undo lần mới nhất trước: LIFO. `push`, `peek`, `pop` O(1), nhưng toàn bộ Undo còn cập nhật Heap O(log n) và lưu CSV O(n + t).
- **Undo có xóa lịch sử không?** Không. Đánh dấu `UNDONE`, bỏ khỏi Stack; khởi động lại chỉ đưa `ACTIVE` vào Stack.
- **Khi nào từ chối Undo?** Stack rỗng, sản phẩm đã xóa, giao dịch không còn hiệu lực hoặc hoàn tác lần nhập làm tồn âm.
- **Doanh thu có phải lợi nhuận?** Không. Chỉ cộng `OUT` + `ACTIVE` theo giá lúc giao dịch; sửa giá sản phẩm sau đó không đổi doanh thu cũ.
