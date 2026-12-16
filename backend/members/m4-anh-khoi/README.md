# M4 · Min Heap và cảnh báo

**Phùng Anh Khôi · 25110244**

Phụ trách **R06**, máy chủ HTTP và trang tổng quan. Tích hợp theo chức năng do cả nhóm chia nhau, xem [PLAN.md](../../../docs/PLAN.md#5-phân-công-4-thành-viên).

## Đọc file nào?

Đọc **demo → heap → heap_index → alerts**.

- [demo.java](demo.java): 7 sản phẩm, Top 5 tồn thấp và cảnh báo theo ngưỡng.
- [heap.java](heap.java): Heap mảng theo `(tồn kho, SKU)`, thêm/xóa/cập nhật, kiểm tra bất biến và snapshot.
- [heap_index.java](heap_index.java): bảng băm tự viết lưu `SKU → vị trí`, giúp tìm chỗ cập nhật/xóa trong Heap.
- [alerts.java](alerts.java): Top K không phá Heap (Heap phụ chứa chỉ số) và ngưỡng `reorderLevel` từng sản phẩm.
- [m4_test.java](../../tests/m4_test.java): 6 kiểm thử về thứ tự Heap, cập nhật, xóa, Top K, cảnh báo và dữ liệu lớn.

Phối hợp: M4 phụ trách [server.java](../../app/server.java), khởi tạo/khóa trong [inventory.java](../../app/inventory.java), trang [tổng quan](../../../frontend/src/routes/index.tsx), [cảnh báo](../../../frontend/src/routes/alerts.tsx) và tab Heap. Các phần tích hợp khác được chia theo nghiệp vụ.

## Chạy thử

Chạy tại thư mục gốc repository:

```powershell
npm run demo -- m4
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend/build/classes stockflow.tests.m4_test
npm run check:bridge
```

Demo chạy trên 7 sản phẩm trong RAM; `check:bridge` kiểm tra API thật bằng tiến trình và dữ liệu tạm riêng.

## Trình bày trong 2 phút

1. **Bài toán (20 giây):** “Em dùng Min Heap để lấy các sản phẩm tồn thấp mà không sắp xếp lại cả kho mỗi lần.”
2. **Top 5 (40 giây):** đọc kết quả demo: **HP-02: 0 → HP-07: 2 → HP-03: 4 → HP-04: 4 → HP-05: 12**. Khi bằng tồn, so SKU. Số phần tử trước/sau Top K đều **7**.
3. **Phân biệt cảnh báo (30 giây):** **HP-04 tồn 4, ngưỡng 3** lọt Top K nhưng không cảnh báo; **HP-05 tồn 12, ngưỡng 20** vẫn cảnh báo. Hai danh sách trả lời hai câu hỏi khác nhau.
4. **Tích hợp (30 giây):** trên web, xuất hàng một SKU rồi xem lại vị trí Heap/cảnh báo. M3 xử lý giao dịch, hệ thống gọi Heap cập nhật tồn dưới cùng khóa ghi.

Khi mở code, tập trung **`siftUp`, `siftDown`, `update`, `getTopLowestStock`**; chỉ `indexMap` khi giải thích vì sao cập nhật được nhanh, và `alerts` khi giải thích Top K.

## Cần trả lời được

- **Toàn bộ mảng đã sắp xếp chưa?** Chưa. Mỗi cha nhỏ hơn hoặc bằng con; chỉ gốc chắc chắn nhỏ nhất.
- **Cập nhật/xóa thế nào?** Tìm vị trí bằng bảng chỉ số O(1) trung bình rồi vun lên/xuống O(log n); `peek` O(1).
- **Top K có phá Heap không?** Không. Dùng Heap phụ chứa chỉ số ứng viên; O(k log k) với k ≥ 2, bộ nhớ phụ O(k); k = 1 là O(1).
- **Ai kiểm tích hợp?** M1 kiểm CRUD; M2 kiểm khoảng giá/chỉ mục/đo; M3 kiểm giao dịch/CSV; M4 kiểm Heap/cảnh báo/HTTP. Mỗi người kiểm phần mình qua API chung.
