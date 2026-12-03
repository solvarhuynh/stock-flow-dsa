# Yêu cầu đồ án — Đề tài 09: Quản lý kho hàng

Học phần **Cấu trúc dữ liệu và giải thuật (DASA230179)** · HCMUTE

**GVHD: Lê Quang Thái** · Dự án: **StockFlow**

Tổng hợp từ `DoAn_DanhSachDeTai.docx` và `Buoi01_Slide.pdf` theo thông tin nhóm cung cấp; hai tệp gốc hiện không có trong repository để đối chiếu.

## 1. Chức năng bắt buộc

Cửa hàng cần quản lý hàng nghìn sản phẩm, theo dõi nhập/xuất và cảnh báo hàng sắp hết.

- **R01:** Thêm, sửa, xóa sản phẩm.
- **R02:** Tra cứu theo mã bằng bảng băm hoặc cây AVL tự cài đặt.
- **R03:** Liệt kê sản phẩm trong khoảng giá theo thứ tự tăng dần bằng cây nhị phân tìm kiếm.
- **R04:** Nhập hàng, xuất hàng.
- **R05:** Lưu lịch sử giao dịch.
- **R06:** Dùng Heap tìm các sản phẩm có tồn kho thấp nhất để cảnh báo.

## 2. Chức năng nâng cao

- **A01:** Báo cáo doanh thu theo ngày, tháng.
- **A02:** Hoàn tác giao dịch nhập/xuất vừa thực hiện.

Hai chức năng này không bắt buộc; nhóm chọn triển khai cả hai. Các mã R01–R06, A01–A02 là ký hiệu nội bộ.

## 3. Yêu cầu thực hiện

- Nhóm 4–5 sinh viên; mã nguồn Java.
- Tự cài đặt các cấu trúc dữ liệu chính; không dùng `HashMap`, `TreeMap`, `TreeSet`, `PriorityQueue`, `Stack` hoặc `ArrayDeque` để thay thế.
- Được dùng thư viện cho phần phụ như danh sách, ngày giờ, đọc/ghi file và giao diện.
- Giải thích lựa chọn cấu trúc, phân tích Big-O và đối chiếu bằng số liệu thực nghiệm.
- Ghi rõ nguồn tham khảo và phần có AI hỗ trợ trong báo cáo. Sao chép không ghi nguồn bị 0 điểm đồ án.
- Mọi thành viên phải giải thích được mã nguồn của nhóm khi vấn đáp.

## 4. Sản phẩm phải nộp

- Mã nguồn, README hướng dẫn biên dịch/chạy và bộ dữ liệu mẫu.
- Slide tối đa **12 trang**.
- Báo cáo tối đa **15 trang**, gồm 6 phần:
  1. Bài toán.
  2. Thiết kế cấu trúc dữ liệu và lý do chọn.
  3. Thuật toán chính và độ phức tạp.
  4. Kết quả chạy thử và đo thực nghiệm.
  5. Phân công và mức đóng góp của từng thành viên.
  6. Tài liệu tham khảo và khai báo sử dụng AI.

## 5. Chấm điểm và bảo vệ

- **Cài đặt: 40%** — đủ chức năng, chạy đúng, tự cài đặt cấu trúc chính, code rõ ràng.
- **Lựa chọn và phân tích: 25%** — chọn cấu trúc phù hợp, Big-O đúng, có thực nghiệm.
- **Báo cáo: 15%** — đủ 6 phần, trích dẫn rõ ràng.
- **Trình bày và vấn đáp: 20%** — demo và giải thích code; đánh giá riêng từng người.

Mỗi nhóm có **10 phút demo và 5 phút vấn đáp**. Giảng viên có thể hỏi bất kỳ đoạn code nào của nhóm.
