# M2 · AVL và đánh giá tìm kiếm

**Huỳnh Thanh Huy · 25110210**

Phụ trách **R03**, kiểm tra tính nhất quán chỉ mục và thực nghiệm tìm kiếm. Đây là phạm vi được phân lại để giảm tải M1 và M4.

## Đọc file nào?

Đọc **demo → avl → check**; `avl_view` chỉ là dữ liệu vẽ cây. Bộ đo tìm kiếm nằm trong `backend/benchmark/`, đọc sau khi hiểu thuật toán.

- [demo.java](demo.java): 8 sản phẩm, có trùng giá; tìm khoảng và kiểm tra ba chỉ mục.
- [avl.java](avl.java): chèn/xóa, 4 phép cân bằng, tìm khoảng, duyệt cây — phần thuật toán chính.
- [avl_view.java](avl_view.java): dựng dữ liệu cây SVG cho DSA Lab, không sửa cây.
- [check.java](check.java): kiểm tra bất biến AVL và đối chiếu số lượng, thứ tự, tham chiếu Hash/AVL, Heap.
- [hash_bench.java](../../benchmark/hash_bench.java): chạy/in so sánh Linear, Binary, Hash, gồm tìm thấy và không thấy.
- [search_cases.java](../../benchmark/search_cases.java): đo theo kích thước, hệ số tải và khóa va chạm; dùng Hash của M1.
- [m2_test.java](../../tests/m2_test.java): 9 kiểm thử về phép xoay, trùng giá, sửa giá, dữ liệu lớn và dữ liệu không hợp lệ.

Phối hợp: M2 phụ trách khoảng giá trong [inventory.java](../../app/inventory.java), lời gọi kiểm tra/đo trong [lab.java](../../app/lab.java), tab khoảng giá/AVL và trang [Đo hiệu năng](../../../frontend/src/routes/performance.tsx). Bộ đo chung nằm ở [benchmark/](../../benchmark/); M4 cùng kiểm tra phép đo Heap.

## Chạy thử

Chạy tại thư mục gốc repository:

```powershell
npm run demo -- m2
npm run benchmark:m2
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend/build/classes stockflow.tests.m2_test
```

`benchmark:m1` là tên lệnh cũ, vẫn chạy cùng bộ đo để tương thích. Thời gian phụ thuộc máy/JVM; dùng kết quả vừa chạy cho báo cáo.

## Trình bày trong 2 phút

1. **Bài toán (20 giây):** “Để liệt kê tăng dần theo khoảng giá, em dùng AVL với khóa `(giá, SKU)`.”
2. **Kết quả (40 giây):** chạy demo khoảng **200.000–900.000đ**. Có **6 sản phẩm**, tăng dần; hai sản phẩm cùng giá **320.000đ** đều xuất hiện. Chỉ chiều cao, số nút thăm và trạng thái cân bằng.
3. **Tính đúng (30 giây):** giải thích một phép xoay trong `rebalance`, rồi chỉ kết quả kiểm tra đồng bộ Hash/AVL/Heap. Bộ kiểm tra phát hiện lỗi để nhóm sửa; nó không tự sửa dữ liệu.
4. **Thực nghiệm (30 giây):** mở trang Đo hiệu năng, dùng kết quả đã chạy. So sánh Linear/Binary/Hash, chỉ riêng chi phí dựng bảng và sắp xếp; nêu giới hạn khi nhiều khóa va chạm.

Khi mở code, tập trung **`rebalance`, `deleteNode`, `rangeSearchRecursive`, `verifyAll`**. Không chờ chạy cả benchmark ngay giữa phần demo 2 phút.

## Cần trả lời được

- **Vì sao khóa gồm cả SKU?** Để nhiều sản phẩm trùng giá vẫn có vị trí riêng và thứ tự xác định.
- **Tìm khoảng nhanh thế nào?** O(log n + k), với k kết quả; bỏ nhánh chắc chắn ngoài khoảng, duyệt trái–gốc–phải để có thứ tự tăng dần. Chèn/xóa O(log n).
- **Đổi giá thế nào?** Xóa khóa cũ trước khi sửa đối tượng, sau đó chèn khóa mới để tránh nút lỗi thời.
- **Benchmark có chứng minh Big-O không?** Không; số đo hỗ trợ phân tích lý thuyết. Cần nêu kích thước, warmup, số lần lặp, chi phí chuẩn bị và trường hợp xấu nhất.
