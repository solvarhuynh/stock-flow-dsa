# StockFlow — System Design Document (Topic 09)

- **Course:** Data Structures & Algorithms (`DASA230179`)
- **Institution:** Ho Chi Minh City University of Technology and Education (HCMUTE) — Faculty of Information Technology
- **Topic 09:** Inventory Management System (Quản lý kho hàng)
- **Team Size:** 4 members
- **Tech Stack:** Java 17 (JDK `HttpServer`, custom DSA, UTF-8 CSV) · React 19 + TypeScript (Vite, Tailwind CSS 4, Recharts)

---

## 1. Mô tả bài toán

Một cửa hàng cần quản lý hàng nghìn đến hàng chục nghìn sản phẩm, tra cứu nhanh theo mã SKU, tìm kiếm sản phẩm trong một khoảng giá tăng dần, theo dõi chi tiết giao dịch nhập/xuất kho, cảnh báo sớm các mặt hàng sắp hết hoặc hết hàng, thống kê doanh thu theo ngày/tháng và hỗ trợ hoàn tác (Undo) giao dịch nhập/xuất gần nhất.

Dữ liệu lưu bền vững bằng file CSV UTF-8; toàn bộ thao tác nghiệp vụ cốt lõi vận hành trên 4 cấu trúc dữ liệu tự cài đặt bằng Java 17 (không dùng database thay thế cấu trúc dữ liệu).

## 2. Lựa chọn cấu trúc dữ liệu & Lý do

| Nghiệp vụ | Cấu trúc dữ liệu tự cài đặt | Lý do lựa chọn |
| --- | --- | --- |
| Tra cứu & CRUD theo SKU (F01, F02) | **ProductHashTable** (Separate Chaining + Rehash) | Đạt $O(1)$ trung bình thay vì $O(n)$ khi duyệt tuần tự; Separate Chaining hỗ trợ xóa sản phẩm đơn giản, không cần tombstone như Open Addressing. |
| Tìm kiếm khoảng giá tăng dần (F03) | **PriceAVLTree** (khóa kết hợp `(price, sku)`) | Cây nhị phân tìm kiếm tự cân bằng giữ chiều cao $O(\log n)$, cắt tỉa nhánh ngoài khoảng `[minPrice, maxPrice]` để đạt $O(\log n + k)$ và trả về thứ tự tăng dần ngay mà không phải sắp xếp lại. |
| Cảnh báo tồn kho thấp & Top K (F06) | **StockMinHeap** (Binary Min Heap + `SkuIndexMap`) | Nút gốc luôn giữ tồn kho nhỏ nhất ($O(1)$ `peek`), cập nhật/xóa phần tử theo SKU đạt $O(\log n)$ nhờ bảng ánh xạ chỉ số tự viết, lấy Top K không làm thay đổi heap chính trong $O(k \log k)$. |
| Hoàn tác giao dịch gần nhất (F08) | **TransactionStack** (Linked-node LIFO Stack) | Nguyên lý vào sau ra trước (LIFO) tự nhiên cho Undo, mọi thao tác `push / pop / peek` đạt $O(1)$ xấu nhất. |

Lịch sử giao dịch (F05) dùng `ArrayList<Transaction>` theo đúng quy ước bài toán và được lưu bền vững vào `transactions.csv`.

## 3. Mô hình dữ liệu

### Product
```text
sku          : String (khóa duy nhất, bất biến sau khi tạo)
name         : String (không rỗng)
category     : String (không rỗng)
price        : long   (đơn vị VND, >= 0, không dùng double)
stock        : int    (>= 0)
reorderLevel : int    (>= 0)
createdAt    : String (ISO-8601)
updatedAt    : String (ISO-8601)
```

### Transaction
```text
id           : String (TXN-000001, ...)
sku          : String
productName  : String (snapshot tại thời điểm giao dịch)
type         : IN | OUT
quantity     : int    (> 0)
unitPrice    : long   (snapshot đơn giá VND tại thời điểm giao dịch)
totalAmount  : long   (unitPrice * quantity, kiểm tra tràn số)
stockBefore  : int
stockAfter   : int
createdAt    : String (ISO-8601)
note         : String
status       : ACTIVE | UNDONE
```

## 4. Kiến trúc & Quy trình đồng bộ (`InventoryService`)

Mọi thao tác ghi đều đi qua `InventoryService` (có khóa `ReentrantReadWriteLock` bảo vệ đa luồng và rollback khi ghi CSV lỗi):

1. **Thêm sản phẩm:** Validate → `HashTable.put` → `AVL.insert` → `MinHeap.insert` → Lưu `products.csv`.
2. **Sửa giá sản phẩm:** Tìm SKU → `AVL.delete(oldPrice, sku)` → Cập nhật giá → `AVL.insert` → Lưu `products.csv`.
3. **Xóa sản phẩm:** Xóa khỏi `HashTable`, `AVL`, `MinHeap` → Lưu `products.csv` (giữ nguyên `transactions.csv` để không mất dấu vết lịch sử).
4. **Nhập / Xuất kho:** Tìm SKU → Kiểm tra hợp lệ & đủ tồn kho (với `OUT`) → Cập nhật `stock` → `MinHeap.update` → Ghi `Transaction` & `Stack.push` → Lưu đồng bộ `products.csv` + `transactions.csv`.
5. **Undo:** `Stack.peek` → Kiểm tra còn `ACTIVE`, sản phẩm còn tồn tại, tồn kho không âm khi hoàn tác `IN` → Khôi phục `stock` → `MinHeap.update` → Đánh dấu `UNDONE` → `Stack.pop` → Lưu CSV.

## 5. Phân công 4 thành viên

| ID | MSSV | Họ và tên | Module phụ trách |
| --- | --- | --- | --- |
| M1 | 24133903 | Huỳnh Trung Nghĩa | `Product`, `ProductHashTable`, `ProductCsvStorage`, CRUD & UI Sản phẩm |
| M2 | 25110210 | Huỳnh Thanh Huy | `PriceAVLTree` (LL/RR/LR/RL, Range Search) & UI Tìm khoảng giá / AVL Visualizer |
| M3 | 25110211 | Lê Quang Huy | `Transaction`, `TransactionStack`, `TransactionService`, `RevenueService` & UI Nhập/Xuất, Báo cáo |
| M4 | 25110244 | Phùng Anh Khôi | `StockMinHeap`, `AlertService`, `InventoryService`, `StockFlowServer`, Dashboard, Integration Tests |

## 6. Độ phức tạp các thao tác chính

| Thao tác | Độ phức tạp lõi | Chi phí phụ / Lưu ý thực tế |
| --- | --- | --- |
| Tra cứu sản phẩm theo SKU | $O(1)$ trung bình ($O(n)$ xấu nhất) | Rehash tự động khi load factor > 0.75 |
| Thêm / Xóa sản phẩm | $O(\log n)$ | `HashTable` $O(1)$ TB + `AVL` $O(\log n)$ + `MinHeap` $O(\log n)$ + ghi CSV $O(n)$ |
| Sửa giá sản phẩm | $O(\log n)$ | Xóa nút giá cũ + chèn nút giá mới trên AVL + ghi CSV $O(n)$ |
| Tìm khoảng giá `[min, max]` | $O(\log n + k)$ | `k` là số kết quả trả về; chưa tính xuất JSON |
| Nhập / Xuất kho | $O(\log n)$ | Tra cứu SKU $O(1)$ + cập nhật MinHeap $O(\log n)$ + `Stack.push` $O(1)$ + ghi CSV $O(n + t)$ |
| Xem tồn kho thấp nhất (`peek`) | $O(1)$ | Đọc trực tiếp phần tử gốc `heap[0]` |
| Xem Top K tồn kho thấp nhất | $O(k \log k)$ | Không làm thay đổi Min Heap chính |
| Liệt kê cảnh báo ngưỡng `reorderLevel` | $O(n + a \log a)$ | `a` là số sản phẩm chạm ngưỡng riêng của chúng |
| Undo giao dịch gần nhất | $O(\log n)$ | `Stack.peek/pop` $O(1)$ + cập nhật MinHeap $O(\log n)$ + ghi CSV |
| Thống kê doanh thu ngày / tháng | $O(t + p + d \log d)$ | `t` giao dịch, `p` sản phẩm, `d` kỳ báo cáo |
