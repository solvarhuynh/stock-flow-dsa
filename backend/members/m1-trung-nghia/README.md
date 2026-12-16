# M1 · Sản phẩm và bảng băm

**Huỳnh Trung Nghĩa · 24133903**

Phụ trách **R01, R02**: quản lý sản phẩm, lưu CSV và tra cứu SKU bằng Hash Table.

## Đọc file nào?

Đọc theo thứ tự **demo → hash → products**; mở `hash_view` khi cần giải thích dữ liệu hình minh họa.

- [demo.java](demo.java): tra SKU, va chạm và băm lại trên bảng nhỏ.
- [hash.java](hash.java): hàm băm, chuỗi liên kết, thêm/tìm/xóa, rehash — phần thuật toán chính.
- [products.java](products.java): kiểm tra dữ liệu, lọc sản phẩm; lớp `csv` cuối file đọc/ghi sản phẩm.
- [hash_view.java](hash_view.java): trace tra cứu, kiểu kết quả và thống kê/snapshot bucket.
- [m1_test.java](../../tests/m1_test.java): 6 kiểm thử, gồm 100.000 sản phẩm và CSV tiếng Việt có dấu phẩy/ngoặc kép. Kiểm thử của cả nhóm nằm trong `backend/tests/`.

Phối hợp: M1 phụ trách CRUD trong [actions.java](../../app/actions.java), tab quản lý/tra SKU ở [products.tsx](../../../frontend/src/routes/products.tsx) và tab Hash trong DSA Lab. **M2 nhận bộ kiểm tra chỉ mục và benchmark tìm kiếm**; M1 cần giải thích cơ chế Hash được đo.

## Chạy thử

Chạy tại thư mục gốc repository:

```powershell
npm run demo -- m1
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend/build/classes stockflow.tests.m1_test
```

Demo dùng bản sao dữ liệu mẫu trong RAM, in từng bước bằng tiếng Việt. Thêm `--json` khi cần dữ liệu thô. Kiểm thử riêng cần chạy build trước.

## Trình bày trong 2 phút

1. **Bài toán (20 giây):** “Em quản lý sản phẩm và tìm theo mã SKU. Bảng băm giúp tránh duyệt toàn bộ kho cho mỗi lần tra.”
2. **Tra SKU (40 giây):** chạy demo, chỉ sản phẩm tìm được và bucket tương ứng. Giải thích `SKU → djb2 → chỉ số bucket → duyệt chuỗi nếu va chạm`.
3. **Băm lại (40 giây):** bảng nhỏ có 3 sản phẩm, capacity 4. Thêm sản phẩm thứ 4 làm tải dự kiến `4/4 > 0,75`, nên chuyển sang capacity 11. Chỉ bucket trước/sau để thấy khóa được phân phối lại.
4. **Nghiệp vụ (20 giây):** trên web, thêm SKU mới rồi thử thêm trùng SKU. Lần thứ hai bị từ chối; CSV được lưu để khởi động lại vẫn còn sản phẩm.

Khi mở code, tập trung **`computeHash`, `findEntry`, `put`, `remove`, `rehash`**; không cần đọc toàn bộ file trước lớp.

## Cần trả lời được

- **Vì sao có va chạm?** Nhiều SKU có thể cùng chỉ số bucket; dùng danh sách liên kết để giữ đủ sản phẩm.
- **Có luôn O(1) không?** Tra/tìm/xóa trung bình O(1) khi khóa phân bố tốt, xấu nhất O(n). `put` có chi phí trung bình khấu hao O(1); riêng một lần rehash là O(n).
- **Sửa giá liên quan gì AVL?** CRUD phải xóa khóa `(giá cũ, SKU)` khỏi AVL trước khi đổi giá rồi chèn lại. Một đối tượng sản phẩm được dùng chung giữa các chỉ mục.
- **Chi phí lưu CSV?** Ghi lại sản phẩm là O(n), nên CRUD hoàn chỉnh có thể chậm hơn riêng bước Hash.

Phân công chung nằm trong [PLAN.md](../../../docs/PLAN.md#5-phân-công-4-thành-viên).
