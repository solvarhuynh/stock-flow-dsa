# StockFlow — Kế hoạch Thiết kế & Phân công (PLAN)

> Tài liệu hợp nhất thiết kế kỹ thuật, kiến trúc hệ thống, phân công 4 thành viên và trạng thái triển khai thực tế của **StockFlow** (thay thế `DESIGN.md` và `TASKS.md` trước đây).
> Để xem yêu cầu chính thức của giảng viên, mốc nộp bài và tiêu chí chấm điểm, đọc [docs/REQUIREMENTS.md](REQUIREMENTS.md).

---

## 1. Mục tiêu dự án & Stack kỹ thuật

Xây dựng hệ thống quản lý kho hàng cục bộ cho 10.000–100.000 sản phẩm, đáp ứng đủ 6 chức năng bắt buộc (`R01`–`R06`) và 2 chức năng nâng cao (`A01`–`A02`) trên 4 cấu trúc dữ liệu tự cài đặt bằng **Java 17 Core**:

- **Backend:** Java 17 (0 thư viện JAR ngoài, JDK `HttpServer` trên `127.0.0.1:8080`, biên dịch qua `javac --release 17` và có `backend/pom.xml` tùy chọn).
- **Frontend:** React 19 + TypeScript + Vite 8 + Tailwind CSS 4 + TanStack Router/Query + Recharts (proxy `/api -> 127.0.0.1:8080`).
- **Lưu trữ:** CSV UTF-8 chuẩn RFC-4180, tách `backend/data/sample/` (mẫu mô phỏng tiếng Việt sinh cục bộ) và `backend/data/local/` (dữ liệu chạy thật, gitignored).

---

## 2. Lựa chọn cấu trúc dữ liệu & Lý do

| Nghiệp vụ | Cấu trúc dữ liệu tự cài đặt | Lý do lựa chọn |
| --- | --- | --- |
| Tra cứu & CRUD theo SKU (`R01`, `R02`) | **`ProductHashTable`** (Separate Chaining + `nextPrime` rehash) | Đạt $O(1)$ trung bình thay vì $O(n)$ duyệt tuần tự; Separate Chaining xóa sản phẩm dễ dàng, không cần tombstone; chọn dung lượng nguyên tố tránh bội số của `33` (`djb2`), giảm 85.4% collision ở 10.000 SP. |
| Tìm kiếm khoảng giá tăng dần (`R03`) | **`PriceAVLTree`** (khóa kết hợp `(price, sku)`) | Giữ chiều cao $O(\log n)$, cắt tỉa nhánh ngoài `[minPrice, maxPrice]` để đạt $O(\log n + k)$ và trả thứ tự tăng dần trực tiếp không cần sắp xếp lại; khóa `(price, sku)` xử lý nhiều sản phẩm trùng giá. |
| Cảnh báo tồn kho thấp & Top K (`R06`) | **`StockMinHeap`** (Binary Min Heap + `SkuIndexMap`) | Nút gốc luôn là sản phẩm tồn thấp nhất ($O(1)$ `peek`); `SkuIndexMap` tự viết giúp `update`/`remove` đạt $O(\log n)$; `getTopK(k)` dùng heap phụ nên không làm thay đổi heap chính ($O(k \log k)$). |
| Hoàn tác giao dịch gần nhất (`A02`) | **`TransactionStack`** (Linked-node LIFO Stack) | Nguyên lý LIFO tự nhiên cho Undo, mọi thao tác `push / pop / peek` đạt $O(1)$ xấu nhất. |

Lịch sử giao dịch (`R05`) sử dụng `ArrayList<Transaction>` (phần phụ được phép dùng thư viện) và lưu bền vững vào `transactions.csv`.

---

## 3. Mô hình dữ liệu & Kiến trúc đồng bộ

### Schema dữ liệu chính
- **`Product`** (`backend/shared/Product.java`): `sku` (khóa duy nhất, bất biến), `name`, `category`, `price` (`long` VND `>= 0`, không dùng `double`), `stock` (`int >= 0`), `reorderLevel` (`int >= 0`), `createdAt`, `updatedAt`.
- **`Transaction`** (`backend/shared/Transaction.java`): `id` (`TXN-000001`…), `sku`, `productName` (snapshot), `type` (`IN` | `OUT`), `quantity` (`> 0`), `unitPrice` (`long` snapshot), `totalAmount` (`Math.multiplyExact`), `stockBefore`, `stockAfter`, `createdAt`, `note`, `status` (`ACTIVE` | `UNDONE`).

### Quy trình đồng bộ qua `InventoryService` (M4 điều phối, M1 kiểm chứng nhất quán)
Mỗi SKU dùng **một đối tượng `Product` duy nhất trong RAM** (Single Source of Truth), bảo vệ bởi `ReentrantReadWriteLock`, ghi CSV atomic (`.tmp` → `Files.move`) kèm rollback bộ nhớ khi I/O lỗi, và kiểm chứng bằng `DataConsistencyChecker` (M1):

1. **Thêm sản phẩm:** Validate → `HashTable.put` → `AVL.insert` → `MinHeap.insert` → Lưu `products.csv`.
2. **Sửa giá:** Tìm SKU → `AVL.delete(oldPrice, sku)` **trước** khi `setPrice` → `AVL.insert` → Lưu `products.csv`.
3. **Xóa sản phẩm:** Xóa khỏi `HashTable`, `AVL`, `MinHeap` → Lưu `products.csv` (**giữ nguyên** `transactions.csv`).
4. **Nhập / Xuất:** Kiểm tra hợp lệ & không tồn âm → cập nhật `stock` → `MinHeap.update` → ghi `Transaction` & `Stack.push` → Lưu 2 file CSV.
5. **Undo:** `Stack.peek` → kiểm tra còn `ACTIVE`, sản phẩm còn tồn tại, Undo `IN` không gây tồn âm → khôi phục `stock` → `MinHeap.update` → đánh dấu `UNDONE` → `Stack.pop` → Lưu 2 file CSV. Khi restart, Stack tự tái tạo từ các giao dịch `ACTIVE` trong `transactions.csv`.

---

## 4. Độ phức tạp các thao tác chính

| Thao tác | Độ phức tạp lõi | Chi phí phụ / Lưu ý thực tế |
| --- | --- | --- |
| Tra cứu SKU (`ProductHashTable.get`) | $O(1)$ TB · $O(n)$ xấu nhất | Tự rehash $O(n)$ khi load factor > `0.75` (`put` $O(1)$ amortized) |
| Thêm / Xóa sản phẩm | $O(\log n)$ | Hash $O(1)$ TB + AVL $O(\log n)$ + MinHeap $O(\log n)$ + ghi CSV $O(n)$ |
| Sửa giá sản phẩm | $O(\log n)$ | Xóa nút giá cũ + chèn nút mới trên AVL + ghi CSV $O(n)$ |
| Tìm khoảng giá `[min, max]` | $O(\log n + k)$ | `k` là số kết quả khớp; chưa tính xuất JSON |
| Nhập / Xuất kho | $O(\log n)$ | Tra SKU $O(1)$ + MinHeap $O(\log n)$ + Stack $O(1)$ + ghi CSV $O(n + t)$ |
| Xem tồn thấp nhất (`peek`) / Top K | $O(1)$ / $O(k \log k)$ | Không làm thay đổi Min Heap chính |
| Cảnh báo ngưỡng `reorderLevel` | $O(n + a \log a)$ | `a` là số sản phẩm chạm ngưỡng riêng |
| Undo giao dịch gần nhất | $O(\log n)$ | Stack $O(1)$ + MinHeap $O(\log n)$ + ghi CSV |
| Báo cáo doanh thu ngày / tháng | $O(t d + p + d \log d)$ | `t` giao dịch, `p` sản phẩm, `d` kỳ, tìm kỳ tuyến tính; chỉ tính `OUT` + `ACTIVE` |

---

## 5. Phân công 4 thành viên & Trạng thái triển khai thực tế

> **Ghi chú trung thực học thuật:** Bảng dưới phản ánh phân công dự kiến và trạng thái mã nguồn hiện có trong repository. Từng thành viên cần trực tiếp đọc hiểu, chạy kiểm thử và bảo vệ phần việc của mình.

| ID | Thành viên (MSSV) | Phạm vi chính | Thư mục |
| --- | --- | --- | --- |
| **M1** | Huỳnh Trung Nghĩa (`24133903`) | Core Product Management, Data Consistency & Performance Optimization | `backend/members/m1-trung-nghia/` |
| **M2** | Huỳnh Thanh Huy (`25110210`) | Search Engine (`PriceAVLTree`, khoảng giá, AVL Visualizer) | `backend/members/m2-thanh-huy/` |
| **M3** | Lê Quang Huy (`25110211`) | Inventory Transactions (IN/OUT, History, `TransactionStack`, Undo, Revenue) | `backend/members/m3-quang-huy/` |
| **M4** | Phùng Anh Khôi (`25110244`) | Stock Alerts (`StockMinHeap`, `AlertService`), `InventoryService`, API & Integration | `backend/members/m4-anh-khoi/` |

### Chi tiết nhiệm vụ & trạng thái kiểm chứng

| Task ID | TV | Hạng mục | Yêu cầu | Tiêu chí hoàn thành | Trạng thái |
| --- | --- | --- | --- | --- | --- |
| `M1-01` | M1 | `ProductHashTable` (chaining, `nextPrime` rehash, collision stats) | `R02` | Không dùng `HashMap`, giảm collision bằng capacity nguyên tố | **VERIFIED** |
| `M1-02` | M1 | `Product`, `ProductService`, `ProductCsvStorage` | `R01` | Giá `long` VND, validate đầu vào, CSV UTF-8 atomic | **VERIFIED** |
| `M1-03` | M1+M4 | `DataConsistencyChecker` & quy tắc đồng bộ | `R01`–`A02` | Kiểm chứng đồng bộ Hash / AVL / Heap sau mọi thao tác & restart | **VERIFIED** |
| `M1-04` | M1 | `HashBenchmark` (Linear vs Binary vs Hash, 100..100k, LF, key dist) | `R02` | Chạy đo thật qua `npm run benchmark:m1` (gồm worst-case `djb2`) | **VERIFIED** |
| `M1-05` | M1 | Hash Visualizer (Sandbox Java an toàn + kho thật + trước/sau Rehash) | `R02` | Build & API `hash_sandbox` PASS; chưa click tay trên Chrome | **IMPLEMENTED / BUILD VERIFIED** |
| `M1-06` | M1 | `M1Test` (gồm 100k SP), `IntegrationTest` & `PRESENTATION.md` | `R01`–`R02` | Pass 7/7 `M1Test` + 4/4 `IntegrationTest` | **VERIFIED** |
| `M2-01` | M2 | `PriceAVLTree` (LL/RR/LR/RL, `(price, sku)`, `rangeSearch`, `updatePrice`) | `R03` | Không dùng `TreeMap`/`TreeSet`, pass 8/8 `M2Test` | **VERIFIED** |
| `M2-02` | M2 | `M2Demo`, UI Khoảng giá & AVL Tree SVG Visualizer | `R03` | Pass `npm run demo -- m2` & frontend build | **VERIFIED** |
| `M3-01` | M3 | `Transaction`, `TransactionService` (IN/OUT), `TransactionCsvStorage` | `R04`, `R05` | Chặn tồn âm & tràn số, bền vững sau restart | **VERIFIED** |
| `M3-02` | M3 | `TransactionStack` & Undo an toàn | `A02` | Không dùng `java.util.Stack`, giữ dấu vết `UNDONE`, tái tạo khi restart | **VERIFIED** |
| `M3-03` | M3 | `RevenueService` (ngày/tháng theo snapshot `OUT` + `ACTIVE`) & `M3Test` | `A01` | Pass 6/6 `M3Test`, `npm run demo -- m3` | **VERIFIED** |
| `M4-01` | M4 | `StockMinHeap` (+ `SkuIndexMap`), `AlertService` (Top K vs `reorderLevel`) | `R06` | Không dùng `PriorityQueue`/`HashMap`, Top K không phá hủy, pass 6/6 `M4Test` | **VERIFIED** |
| `M4-02` | M4 | `InventoryService`, `StockFlowServer`, `BenchmarkService`, khung Frontend | Chung | Pass `npm run check:bridge`, `npm run backend:benchmark`, `vite build` | **VERIFIED** |

---

## 6. Tiến độ Milestone & Công việc tiếp theo

| Giai đoạn | Mục tiêu | Trạng thái |
| --- | --- | --- |
| **MS1** | Chuyển đổi C++ → Java 17, cấu trúc phẳng 4 thành viên & phân công | Hoàn tất |
| **MS2** | Tự cài đặt Hash Table, AVL Tree, Min Heap, Stack + 27 unit tests | Hoàn tất (`VERIFIED`) |
| **MS3** | CRUD, khoảng giá, nhập/xuất, lịch sử, cảnh báo & nhất quán dữ liệu | Hoàn tất (`VERIFIED`) |
| **MS4** | Undo, Doanh thu, DSA Lab (Sandbox/SVG), Benchmark & tích hợp Frontend | Hoàn tất build & API (`check:bridge` PASS) |
| **MS5** | Kiểm thử tay trình duyệt, Bản thiết kế Buổi 10, Báo cáo ≤ 15 trang, Slide ≤ 12 trang, luyện vấn đáp | **Đang thực hiện** |

### Việc cần làm tiếp theo của nhóm
1. **Kiểm thử trực tiếp trên trình duyệt:** Chạy `npm run dev` và duyệt thực tế cả 8 màn hình tại `http://localhost:5173` (hiện chưa xác minh tự động do Chrome máy local chưa bật remote debugging).
2. **Buổi 10:** Rút gọn mục 2–5 của tài liệu này thành bản thiết kế **1–2 trang** nộp giảng viên.
3. **Buổi 14 → Trước Buổi 17:** Mỗi thành viên tự học module của mình (`backend/members/<member>/README.md`), chạy demo/test, cùng hoàn thiện báo cáo (≤ 15 trang, trích số liệu benchmark thực tế) và slide (≤ 12 trang).
4. **Buổi 17–18:** Tập demo 10 phút kết hợp nút **Chế độ bảo vệ** trên giao diện và luyện vấn đáp 5 phút/người.
