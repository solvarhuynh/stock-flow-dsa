# Yêu cầu đồ án — StockFlow (Đề tài 09: Quản lý kho hàng)

> Tài liệu tổng hợp chính thức cho toàn nhóm StockFlow, phân biệt rõ: **(1) Yêu cầu chính thức của giảng viên**, **(2) Yêu cầu nâng cao của đề tài**, **(3) Quyết định thiết kế của nhóm**, và **(4) Tiêu chí chất lượng nội bộ**.
>
> *Ghi chú xác minh nguồn:* Hai tệp gốc `DoAn_DanhSachDeTai.docx` và `Buoi01_Slide.pdf` hiện không có trong workspace; nội dung dưới đây được tổng hợp đầy đủ từ thông tin chính thức do nhóm cung cấp từ hai tài liệu trên.

---

## 1. Thông tin học phần

- **Trường:** Trường Đại học Công nghệ Kỹ thuật TP.HCM (HCMUTE)
- **Khoa:** Khoa Công nghệ Thông tin
- **Học phần:** Cấu trúc dữ liệu và giải thuật (`DASA230179`)
- **Giảng viên hướng dẫn:** ThS. Lê Quang Thái
- **Đề tài 09:** Quản lý kho hàng
- **Tên dự án:** StockFlow — Inventory Management System

### Cơ cấu điểm học phần

| Thành phần | Tỷ lệ |
| --- | ---: |
| Điểm danh | 10% |
| Kiểm tra giữa kỳ | 40% |
| Đồ án cuối kỳ | 50% |

- Bài tập về nhà không tính điểm riêng.
- **Quy định chuyên cần:** Sinh viên vắng quá **20%** số buổi học không được dự kiểm tra giữa kỳ và không được báo cáo đồ án.

---

## 2. Mục tiêu học phần (Chuẩn đầu ra)

| Mã | Chuẩn đầu ra học phần | Liên hệ với StockFlow |
| --- | --- | --- |
| **CLO1** | Hiểu cách tổ chức và thao tác của các cấu trúc dữ liệu | Nắm rõ cách hoạt động của Hash Table, AVL Tree, Min Heap và Stack trong bài toán kho hàng |
| **CLO2** | Phân tích độ phức tạp thuật toán bằng Big-O | Phân tích đúng trung bình / xấu nhất cho từng thao tác và đối chiếu bằng benchmark thực tế |
| **CLO3** | Tự cài đặt cấu trúc dữ liệu và thuật toán bằng Java | Tự viết 4 cấu trúc lõi bằng Java 17, không dùng lớp có sẵn trong `java.util` thay thế |
| **CLO4** | Lựa chọn giải pháp phù hợp bài toán thực tế và giải thích lý do | Giải thích được vì sao dùng Hash Table cho SKU, AVL cho khoảng giá, Min Heap cho tồn kho thấp và Stack cho Undo |

---

## 3. Quy định chung của đồ án

- Mỗi nhóm gồm **4–5 sinh viên**.
- Trước **Buổi 3**, đăng ký danh sách thành viên và 3 đề tài theo thứ tự ưu tiên trên UTEX.
- Mỗi đề tài chỉ giao cho một nhóm; nhóm đăng ký trước được xét trước.
- Nhóm có thể đề xuất đề tài ngoài danh sách nếu sử dụng ít nhất 2 cấu trúc dữ liệu của môn học và được giảng viên duyệt trước Buổi 3.
- **Các cấu trúc dữ liệu chính phải do nhóm tự cài đặt**, không sử dụng lớp có sẵn trong `java.util` (như `HashMap`, `TreeMap`, `TreeSet`, `PriorityQueue`, `Stack`, `ArrayDeque`) để thay thế cấu trúc dữ liệu chính.
- **Các phần phụ được phép dùng thư viện** (ví dụ `ArrayList`, xử lý ngày giờ, đọc/ghi file, HTTP server, giao diện...).
- Được phép tham khảo tài liệu, Internet và công cụ AI, nhưng **bắt buộc ghi rõ nguồn trong báo cáo**, kể cả nội dung do AI hỗ trợ tạo ra.
- Mọi thành viên phải giải thích được mã nguồn của nhóm khi vấn đáp.
- **Sao chép không ghi nguồn bị 0 điểm đồ án.**

---

## 4. Đề tài 09 — Quản lý kho hàng (Yêu cầu bắt buộc)

**Bài toán chính thức:** Cửa hàng quản lý hàng nghìn sản phẩm, theo dõi nhập xuất và cảnh báo khi hàng sắp hết.

| ID nội bộ* | Yêu cầu chức năng bắt buộc |
| --- | --- |
| `R01` | Thêm, sửa, xóa sản phẩm |
| `R02` | Tra cứu sản phẩm theo mã bằng bảng băm hoặc cây AVL tự cài đặt |
| `R03` | Liệt kê sản phẩm trong một khoảng giá theo thứ tự tăng dần bằng cây nhị phân tìm kiếm |
| `R04` | Nhập hàng, xuất hàng |
| `R05` | Lưu lịch sử giao dịch |
| `R06` | Cảnh báo các sản phẩm có tồn kho thấp nhất bằng heap |

*\*Lưu ý: Các mã `R01`–`R06` và `A01`–`A02` là ký hiệu nội bộ của nhóm để theo dõi tiến độ, không phải mã do giảng viên ban hành.*

- **Cấu trúc dữ liệu chính đề bài nêu:** Cây AVL hoặc bảng băm; Heap.
- **Buổi học liên quan:** Buổi 8 (Bảng băm) · Buổi 13 (Cây nhị phân tìm kiếm & AVL) · Buổi 14 (Heap & hàng đợi ưu tiên). Nhóm vận dụng thêm kiến thức **Stack (Buổi 10)** cho chức năng hoàn tác (Undo).

---

## 5. Yêu cầu nâng cao

| ID nội bộ | Yêu cầu nâng cao chính thức |
| --- | --- |
| `A01` | Báo cáo doanh thu theo ngày, tháng |
| `A02` | Hoàn tác giao dịch nhập xuất vừa thực hiện |

- Các yêu cầu nâng cao **không bắt buộc**; giảng viên dùng để phân biệt nhóm đạt mức điểm cao.
- **Quyết định của nhóm StockFlow:** Triển khai đầy đủ cả hai yêu cầu nâng cao (`A01` và `A02`).

---

## 6. Giải pháp & Quyết định thiết kế của nhóm StockFlow

### Ánh xạ yêu cầu sang giải pháp & phân công 4 thành viên

| Yêu cầu đề bài | Giải pháp StockFlow | Thành viên |
| --- | --- | --- |
| Quản lý & tra cứu sản phẩm (`R01`, `R02`) | Custom Hash Table (`ProductHashTable`) + CSV Storage | **M1** — Huỳnh Trung Nghĩa (`24133903`) |
| Tìm kiếm khoảng giá tăng dần (`R03`) | Custom AVL Tree (`PriceAVLTree`) | **M2** — Huỳnh Thanh Huy (`25110210`) |
| Nhập xuất & lịch sử (`R04`, `R05`) | `TransactionService` + `TransactionCsvStorage` | **M3** — Lê Quang Huy (`25110211`) |
| Hoàn tác giao dịch (`A02`) | Custom Stack (`TransactionStack`) | **M3** — Lê Quang Huy (`25110211`) |
| Báo cáo doanh thu (`A01`) | `RevenueService` | **M3** — Lê Quang Huy (`25110211`) |
| Cảnh báo tồn kho thấp (`R06`) | Custom Min Heap (`StockMinHeap`) + `AlertService` | **M4** — Phùng Anh Khôi (`25110244`) |
| Tích hợp & đồng bộ hệ thống | `InventoryService` & HTTP API (`StockFlowServer`) | **M4**, phối hợp cả nhóm |

- **Mở rộng phạm vi M1:** Ngoài Hash Table, CRUD và lưu trữ sản phẩm, M1 phụ trách quy tắc nhất quán dữ liệu (`DataConsistencyChecker`) và tối ưu hiệu năng tra cứu (`HashBenchmark`), phối hợp với M4 trong việc giữ đồng bộ các cấu trúc dữ liệu.

### Quyết định thiết kế riêng của nhóm (không phải yêu cầu công nghệ bắt buộc của giảng viên)

- Backend **Java 17 Core** (0 thư viện JAR ngoài, JDK `HttpServer`), Frontend **React + TypeScript**, giao tiếp **HTTP/JSON API**, lưu trữ **CSV UTF-8**.
- Tách bạch giao diện, điều phối nghiệp vụ và lưu trữ; tổ chức thư mục backend theo 4 thành viên (`backend/members/m1..m4/`).
- Xây dựng màn hình **DSA Lab** trực quan hóa 4 cấu trúc dữ liệu và bộ **Benchmark** đo thực nghiệm từ 100 đến 100.000 sản phẩm.

> Chi tiết kiến trúc, phân tích độ phức tạp và trạng thái triển khai từng nhiệm vụ xem tại [docs/PLAN.md](PLAN.md) và [README.md](../README.md).

---

## 7. Tiêu chí chấm điểm đồ án

| Tiêu chí | Tỷ lệ | Điều kiện đạt điểm cao |
| --- | ---: | --- |
| **Cài đặt** | 40% | Đủ chức năng bắt buộc, chạy đúng với dữ liệu mẫu và dữ liệu giảng viên thử; tự cài đặt cấu trúc dữ liệu chính; code rõ ràng, đặt tên theo quy ước |
| **Lựa chọn và phân tích** | 25% | Giải thích được vì sao chọn cấu trúc này thay cấu trúc khác; phân tích đúng độ phức tạp từng thao tác; có số liệu đo thực nghiệm khớp với phân tích |
| **Báo cáo** | 15% | Đúng cấu trúc, đầy đủ 6 phần, có trích dẫn nguồn rõ ràng |
| **Trình bày và vấn đáp** | 20% | Demo trôi chảy; từng thành viên trả lời được câu hỏi về code của nhóm (**chấm điểm riêng từng người**) |

**Ý nghĩa thực tế với StockFlow:**
- Giao diện đẹp không thể thay thế thuật toán đúng.
- Chương trình chạy được nhưng không giải thích được thuật toán sẽ mất điểm nặng phần phân tích & vấn đáp.
- Benchmark phải có số liệu đo thật và giải thích được kết quả (kể cả chi phí phụ và trường hợp xấu nhất).
- Mỗi thành viên bắt buộc hiểu cả phần code của 3 thành viên còn lại.

---

## 8. Mốc thời gian chính thức

| Mốc | Nội dung công việc |
| --- | --- |
| **Buổi 1** | Công bố đề tài |
| **Trước Buổi 3** | Đăng ký nhóm và 3 đề tài ưu tiên trên UTEX |
| **Buổi 3** | Giảng viên công bố kết quả xếp đề tài |
| **Buổi 10** | Nộp bản thiết kế 1–2 trang (cấu trúc dữ liệu sẽ dùng, lý do chọn, phân công thành viên) |
| **Buổi 14** | Kiểm tra tiến độ, chạy thử các chức năng chính trước lớp |
| **Buổi 16** | Bốc thăm thứ tự báo cáo |
| **Trước Buổi 17** | **Tất cả các nhóm** nộp toàn bộ sản phẩm trên UTEX (kể cả nhóm báo cáo ở Buổi 18) |
| **Buổi 17 và 18** | Báo cáo và vấn đáp trực tiếp |

---

## 9. Sản phẩm phải nộp

### Mã nguồn
- Mã nguồn Java hoàn chỉnh.
- `README.md` hướng dẫn biên dịch và hướng dẫn chạy.
- Bộ dữ liệu mẫu (`backend/data/sample/`).

### Báo cáo (tối đa 15 trang)
Gồm đầy đủ 6 phần:
1. Bài toán.
2. Thiết kế cấu trúc dữ liệu và lý do chọn.
3. Các thuật toán chính và phân tích độ phức tạp.
4. Kết quả chạy thử và đo thực nghiệm.
5. Phân công và mức đóng góp của từng thành viên.
6. Tài liệu tham khảo và khai báo sử dụng công cụ AI.

### Slide trình bày
- Tối đa **12 trang**.

---

## 10. Quy định trình bày và vấn đáp

Mỗi nhóm có **15 phút** tổng cộng:
- **10 phút:** Chạy thử chương trình trực tiếp, trình bày giải pháp và giải thích lý do chọn từng cấu trúc dữ liệu.
- **5 phút:** Vấn đáp lần lượt từng thành viên.

Giảng viên có thể chỉ vào **một đoạn code bất kỳ** của nhóm để hỏi. Thành viên không giải thích được code của nhóm có thể nhận điểm đồ án thấp hơn các thành viên khác — do đó cả 4 thành viên cần nắm kiến trúc chung, dữ liệu và cả 4 cấu trúc dữ liệu chính.

---

## 11. Checklist hoàn thành đồ án

> Trạng thái kỹ thuật chi tiết từng task được theo dõi tại [docs/PLAN.md](PLAN.md). Checklist dưới đây dùng để đối chiếu trước mỗi mốc nộp bài.

### A. Theo yêu cầu chính thức của giảng viên

- **Chức năng bắt buộc:**
  - [ ] `R01` Thêm, sửa, xóa sản phẩm hoạt động đúng với dữ liệu mẫu và dữ liệu thử mới
  - [ ] `R02` Tra cứu theo mã SKU bằng bảng băm tự cài đặt
  - [ ] `R03` Liệt kê sản phẩm trong khoảng giá tăng dần bằng cây AVL tự cài đặt
  - [ ] `R04` Nhập hàng, xuất hàng chính xác (không để tồn kho âm)
  - [ ] `R05` Lưu lịch sử giao dịch bền vững và đọc lại được sau khi khởi động lại
  - [ ] `R06` Cảnh báo sản phẩm tồn kho thấp nhất bằng Min Heap tự cài đặt
- **Chức năng nâng cao (nhóm chọn làm):**
  - [ ] `A01` Báo cáo doanh thu theo ngày và tháng chính xác
  - [ ] `A02` Hoàn tác (Undo) giao dịch nhập/xuất vừa thực hiện an toàn
- **Chất lượng code & cấu trúc dữ liệu:**
  - [ ] Không dùng `java.util.HashMap`, `TreeMap`, `TreeSet`, `PriorityQueue`, `Stack`, `ArrayDeque` thay cho 4 cấu trúc chính
  - [ ] Mã nguồn rõ ràng, tuân thủ quy ước đặt tên Java
- **Kiểm thử & thực nghiệm:**
  - [ ] Có bộ kiểm thử chạy qua các trường hợp biên và số liệu benchmark đo thực tế khớp phân tích Big-O
- **Sản phẩm nộp:**
  - [ ] Bản thiết kế 1–2 trang nộp **Buổi 10**
  - [ ] Mã nguồn + `README.md` hướng dẫn biên dịch/chạy + dữ liệu mẫu nộp **trước Buổi 17**
  - [ ] Báo cáo ≤ 15 trang đủ 6 phần (có khai báo nguồn & AI)
  - [ ] Slide ≤ 12 trang
- **Thuyết trình & vấn đáp:**
  - [ ] Tập dượt demo 10 phút trôi chảy
  - [ ] Cả 4 thành viên hiểu code toàn nhóm và luyện vấn đáp 5 phút
- **Nguồn tham khảo & liêm chính học thuật:**
  - [ ] Khai báo đầy đủ repository nguồn, dataset (Apache 2.0), sách thuật toán và công cụ AI trong báo cáo và [docs/REFERENCES.md](REFERENCES.md)

### B. Tiêu chí chất lượng nội bộ của nhóm StockFlow

- [ ] Kiểm thử tay toàn bộ 8 màn hình web trên trình duyệt khi chạy `npm run dev`
- [ ] Kiểm chứng tính nhất quán dữ liệu liên cấu trúc (`DataConsistencyChecker`) qua `npm run backend:test` và `npm run check:bridge`
- [ ] Thống nhất kịch bản **Chế độ bảo vệ** trên giao diện và bảng số liệu benchmark giữa 4 thành viên

---

## 12. Nguồn chính thức

- **`DoAn_DanhSachDeTai.docx`:** Quy định chung đồ án, mốc thời gian, sản phẩm phải nộp, tiêu chí chấm điểm và yêu cầu Đề tài 09 — Quản lý kho hàng.
- **`Buoi01_Slide.pdf`:** Slide 3, 7, 9, 10, 11 và 12 — chuẩn đầu ra học phần, cơ cấu điểm, yêu cầu đồ án, công cụ và quy định lớp học.
