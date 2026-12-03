# Kế hoạch triển khai — StockFlow

Phương án kỹ thuật và phân công để thực hiện [yêu cầu đồ án](REQUIREMENTS.md).

## 1. Phương án triển khai

- **Backend:** Java 17 Core, JDK `HttpServer`, không dùng JAR ngoài.
- **Frontend:** React + TypeScript; gọi backend qua HTTP/JSON.
- **Lưu trữ:** CSV UTF-8; mẫu mô phỏng tiếng Việt sinh cục bộ, tách dữ liệu mẫu và dữ liệu làm việc.
- **Tổ chức:** thuật toán và nghiệp vụ đặt theo bốn thư mục thành viên; `backend/app/` điều phối dùng chung.

## 2. Cấu trúc dữ liệu

- **Hash Table:** tra SKU trung bình O(1), xấu nhất O(n); xử lý va chạm bằng chuỗi liên kết, rehash khi hệ số tải vượt 0,75.
- **AVL:** khóa `(giá, SKU)` để giữ sản phẩm trùng giá; chèn/xóa O(log n), tìm khoảng O(log n + k) với k kết quả.
- **Min Heap:** khóa `(tồn kho, SKU)`; xem gốc O(1), cập nhật/xóa O(log n) khi bảng vị trí tra được O(1) trung bình. Top K dùng Heap phụ, không đổi Heap chính: O(k log k) với k ≥ 2, O(1) với k = 1.
- **Stack liên kết:** Undo theo LIFO; `push`, `pop`, `peek` O(1).

Đây là chi phí cấu trúc riêng. Nghiệp vụ còn cập nhật chỉ mục và ghi CSV: sản phẩm O(n), cặp sản phẩm/giao dịch O(n + t), với n sản phẩm và t giao dịch. Thực nghiệm so sánh Linear/Binary/Hash, tìm khoảng AVL và Top K Heap trên 100–100.000 sản phẩm.

## 3. Dữ liệu và đồng bộ

- **Sản phẩm:** SKU duy nhất, bất biến; tên, danh mục, giá nguyên VND không âm, tồn không âm, ngưỡng cảnh báo và thời gian tạo/sửa.
- **Giao dịch:** mã, SKU, tên/đơn giá tại thời điểm phát sinh, loại IN/OUT, số lượng, thành tiền, tồn trước/sau, thời gian, ghi chú và trạng thái ACTIVE/UNDONE.
- Hash giữ một đối tượng sản phẩm cho mỗi SKU; AVL và Heap cùng tham chiếu đối tượng đó. `inventory` giữ khóa suốt mỗi thao tác.
- Sửa giá: xóa khóa AVL cũ trước khi đổi giá rồi chèn lại. Xóa sản phẩm: bỏ khỏi ba chỉ mục, giữ lịch sử giao dịch.
- Nhập/xuất: kiểm tra số lượng và tồn kho, cập nhật Heap, ghi lịch sử và đẩy Stack. Undo kiểm tra hợp lệ, khôi phục tồn, cập nhật Heap, đánh dấu UNDONE rồi lấy khỏi Stack.
- Khởi động lại dựng Stack từ giao dịch ACTIVE. Doanh thu chỉ cộng OUT + ACTIVE theo giá lúc giao dịch.
- Ghi CSV qua tệp tạm và khôi phục khi lỗi I/O; chưa bảo đảm giao dịch hai file khi mất điện giữa lúc ghi.

## 4. Hoàn thiện và bàn giao

Thuật toán, nghiệp vụ, tích hợp API và build frontend đã được kiểm chứng. Phần còn lại:

1. Kiểm thử tay các luồng CRUD, tìm kiếm, nhập/xuất, Undo và cảnh báo trên trình duyệt.
2. Hoàn thiện bản thiết kế, báo cáo và slide theo [quy định nộp bài](REQUIREMENTS.md#4-sản-phẩm-phải-nộp).
3. Mỗi người luyện demo theo README module; cả nhóm ghép kịch bản 10 phút và luyện vấn đáp.

## 5. Phân công 4 thành viên

Đây là trách nhiệm thực hiện và bảo vệ; đóng góp trong báo cáo ghi theo công việc thực tế của từng người.

- **M1 — Huỳnh Trung Nghĩa · 24133903:** Hash, CRUD, CSV sản phẩm; trang sản phẩm và tab Hash/Sandbox. Kiểm thử va chạm, rehash, SKU trùng và lưu sản phẩm. [Hướng dẫn M1](../backend/members/m1-trung-nghia/README.md).
- **M2 — Huỳnh Thanh Huy · 25110210:** AVL, khoảng giá, kiểm tra nhất quán chỉ mục; trang Đo hiệu năng và bộ benchmark tìm kiếm. Kiểm thử phép xoay, trùng giá, đổi giá và đối chiếu chỉ mục. [Hướng dẫn M2](../backend/members/m2-thanh-huy/README.md).
- **M3 — Lê Quang Huy · 25110211:** Stack, nhập/xuất, Undo, CSV giao dịch và doanh thu; trang giao dịch/báo cáo. Kiểm thử tồn âm, Undo, giá snapshot và khôi phục lịch sử. [Hướng dẫn M3](../backend/members/m3-quang-huy/README.md).
- **M4 — Phùng Anh Khôi · 25110244:** Heap, bảng vị trí SKU, Top K, cảnh báo; HTTP, tổng quan và tab Heap. Kiểm thử cập nhật/xóa Heap, Top K, API và đồng thời; phối hợp M2 đo Heap. [Hướng dẫn M4](../backend/members/m4-anh-khoi/README.md).

Phần tích hợp dùng chung chia theo nghiệp vụ:

- `app/inventory`: M4 giữ khởi tạo/khóa; mỗi người giữ truy vấn thuộc module mình.
- `app/actions`: M1 giữ CRUD; M3 giữ nhập/xuất/Undo, phối hợp M4 cập nhật Heap.
- `app/inventory_csv`: M1 và M3 giữ lưu/khôi phục dữ liệu; M4 giữ nạp lúc khởi động.
- `app/lab`: mỗi người giữ trực quan hóa cấu trúc mình; M2 giữ kiểm tra/benchmark.
- `backend/tests`: M2 điều phối kiểm tra nhất quán; cả nhóm kiểm thử nghiệp vụ tương ứng.
