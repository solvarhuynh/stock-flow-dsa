# StockFlow — Task Allocation & Project Schedule

> **Ghi chú trung thực học thuật:** Bảng dưới đây thể hiện phân công dự kiến cho 4 thành viên theo đề tài số 9 và trạng thái mã nguồn hiện có trong repository sau đợt chuyển đổi nền tảng. Từng thành viên cần trực tiếp đọc hiểu, kiểm thử, chỉnh sửa và nắm vững phần code được phân công trước khi bảo vệ.

## 1. Mốc tiến độ chính thức (HCMUTE — DASA230179)

| Mốc | Thời điểm | Nội dung bàn giao |
| --- | --- | --- |
| **Buổi 10** | Thiết kế | Nộp bản thiết kế hệ thống 1–2 trang (dựa trên `docs/DESIGN.md`) |
| **Buổi 14** | Demo giữa kỳ | Demo các chức năng bắt buộc F01–F06 trên dữ liệu thật |
| **Trước Buổi 17** | Nộp sản phẩm | Hoàn thiện mã nguồn, báo cáo (≤ 15 trang), slide (≤ 12 trang), video/demo |
| **Buổi 17–18** | Bảo vệ | Demo trực tiếp 10 phút + Vấn đáp cá nhân 5 phút |

## 2. Roadmap theo Milestone (MS1–MS5)

| Giai đoạn | Mục tiêu | Trạng thái kỹ thuật |
| --- | --- | --- |
| **MS1** | Migration C++ → Java 17, kiến trúc 4 module và phân công | Hoàn tất hạ tầng repo |
| **MS2** | Tự cài đặt Hash Table, AVL Tree, Min Heap, Stack + Unit tests | Đã cài đặt & pass 26 unit tests |
| **MS3** | CRUD, Price Range Search, Stock In/Out, History, Alerts | Đã cài đặt & pass integration tests |
| **MS4** | Undo Transaction, Revenue Reports, Frontend Integration | Đã cài đặt, build frontend & verify API |
| **MS5** | Benchmark thực nghiệm, Báo cáo Word/PDF, Slide, Luyện vấn đáp | Benchmark đã chạy; Báo cáo & Slide nhóm tự hoàn thiện |

## 3. Phân công chi tiết theo thành viên

### M1 — Huỳnh Trung Nghĩa (24133903)

| Task ID | Hạng mục | Chức năng | Phụ thuộc | Tiêu chí hoàn thành (DoD) | Trạng thái repo |
| --- | --- | --- | --- | --- | --- |
| `T1.1` | Mô hình `Product` & validate đầu vào | F01 | — | Giá dùng `long` VND, kiểm tra SKU duy nhất & không âm | VERIFIED |
| `T1.2` | Tự cài đặt `ProductHashTable` | F02 | `T1.1` | Separate chaining, collision tracking, rehash > 0.75, không dùng `HashMap` | VERIFIED |
| `T1.3` | Đọc/ghi `products.csv` chuẩn UTF-8 | F01 | `T1.1` | Xử lý dấu phẩy, ngoặc kép, tiếng Việt, ghi atomic | VERIFIED |
| `T1.4` | Demo `M1Demo`, Unit test `M1Test`, UI Sản phẩm | F01, F02 | `T1.2`, `T1.3` | Pass 6/6 unit test, chạy được `npm run demo -- m1` | VERIFIED |

### M2 — Huỳnh Thanh Huy (25110210)

| Task ID | Hạng mục | Chức năng | Phụ thuộc | Tiêu chí hoàn thành (DoD) | Trạng thái repo |
| --- | --- | --- | --- | --- | --- |
| `T2.1` | Tự cài đặt `PriceAVLTree` (LL, RR, LR, RL) | F03 | `T1.1` | Khóa kết hợp `(price, sku)`, tự cân bằng, không dùng `TreeMap` | VERIFIED |
| `T2.2` | Truy vấn khoảng giá `rangeSearch` | F03 | `T2.1` | Cắt tỉa nhánh $O(\log n + k)$, trả tăng dần, xử lý trùng giá & rỗng | VERIFIED |
| `T2.3` | Cập nhật chỉ mục giá khi sửa sản phẩm | F03 | `T2.1` | Xóa nút giá cũ trước khi chèn giá mới, không để lại nút cũ | VERIFIED |
| `T2.4` | Demo `M2Demo`, Unit test `M2Test`, UI Khoảng giá & AVL Visualizer | F03 | `T2.2`, `T2.3` | Pass 8/8 unit test, chạy được `npm run demo -- m2` | VERIFIED |

### M3 — Lê Quang Huy (25110211)

| Task ID | Hạng mục | Chức năng | Phụ thuộc | Tiêu chí hoàn thành (DoD) | Trạng thái repo |
| --- | --- | --- | --- | --- | --- |
| `T3.1` | Mô hình `Transaction` & `TransactionCsvStorage` | F05 | `T1.1` | Lưu snapshot giá/tên, tồn trước/sau, bền vững sau restart | VERIFIED |
| `T3.2` | Nhập/Xuất kho (`TransactionService`) | F04 | `T3.1` | Chặn tồn kho âm & tràn số, giao dịch lỗi không đổi trạng thái | VERIFIED |
| `T3.3` | Tự cài đặt `TransactionStack` & Undo | F08 | `T3.2` | Push/pop/peek $O(1)$, giữ dấu vết `UNDONE`, tái tạo stack khi restart | VERIFIED |
| `T3.4` | Báo cáo doanh thu ngày/tháng (`RevenueService`) | F07 | `T3.1`, `T3.3` | Chỉ tính `OUT` + `ACTIVE` theo giá snapshot, loại trừ `IN` và `UNDONE` | VERIFIED |
| `T3.5` | Demo `M3Demo`, Unit test `M3Test`, UI Nhập/Xuất & Doanh thu | F04, F05, F07, F08 | `T3.1`–`T3.4` | Pass 6/6 unit test, chạy được `npm run demo -- m3` | VERIFIED |

### M4 — Phùng Anh Khôi (25110244)

| Task ID | Hạng mục | Chức năng | Phụ thuộc | Tiêu chí hoàn thành (DoD) | Trạng thái repo |
| --- | --- | --- | --- | --- | --- |
| `T4.1` | Tự cài đặt `StockMinHeap` + `SkuIndexMap` | F06 | `T1.1` | Không dùng `PriorityQueue`/`HashMap`; `update`/`remove` $O(\log n)$, Top K không phá hủy | VERIFIED |
| `T4.2` | Dịch vụ cảnh báo `AlertService` | F06 | `T4.1` | Tách biệt Top K thấp nhất với danh sách hết hàng / chạm ngưỡng `reorderLevel` | VERIFIED |
| `T4.3` | Điều phối `InventoryService` & `StockFlowServer` | All | M1, M2, M3, `T4.1` | Đồng bộ 4 cấu trúc, khóa đa luồng, HTTP API + 4 member routes | VERIFIED |
| `T4.4` | Integration tests, Benchmark & Khung Frontend chung | All | `T4.3` | Pass `IntegrationTest`, `check:bridge`, `BenchmarkCli`, frontend build | VERIFIED |

## 4. Hạng mục nhóm cần trực tiếp hoàn thiện trước Buổi 17

- Viết báo cáo đồ án (≤ 15 trang) sử dụng số liệu benchmark thực nghiệm từ `npm run backend:benchmark`.
- Thiết kế slide thuyết trình (≤ 12 trang) và phân chia kịch bản demo 10 phút (kết hợp nút **Chế độ bảo vệ** trên giao diện).
- Mỗi thành viên tự chạy test, trace thuật toán và luyện trả lời các câu hỏi vấn đáp trong `backend/members/<member>/README.md`.
