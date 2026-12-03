# Tài liệu Thuyết trình & Vấn đáp — M1 (Huỳnh Trung Nghĩa · 24133903)

- **Dự án:** StockFlow — Inventory Management System (HCMUTE · DASA230179 · Đề tài 09)
- **Vai trò M1:** Core Product Management, Data Consistency & Performance Optimization
- **Module:** `backend/members/m1-trung-nghia/`
- **Câu hỏi trọng tâm:** *Làm thế nào để quản lý hàng nghìn đến hàng trăm nghìn sản phẩm, tra cứu nhanh theo SKU và đảm bảo dữ liệu nhất quán giữa nhiều cấu trúc dữ liệu?*

---

## 1. Bài toán quản lý hàng nghìn sản phẩm

Trong thực tế quản lý kho (10.000–100.000 mã hàng), mọi thao tác nghiệp vụ — từ kiểm tra thông tin sản phẩm, sửa giá, nhập kho, xuất kho đến hoàn tác — đều bắt đầu bằng bước **tìm đúng sản phẩm theo mã SKU**. Đồng thời, hệ thống phải ngăn trùng mã SKU, kiểm tra hợp lệ dữ liệu, lưu bền vững ra file CSV UTF-8 và khôi phục chính xác sau khi khởi động lại.

## 2. Hạn chế của tìm kiếm tuần tự (Linear Search) & Binary Search

- **Linear Search ($O(n)$):** Khi kho có 100.000 sản phẩm, mỗi lần tra cứu một SKU không tồn tại phải duyệt đủ 100.000 phần tử (~2.78 ms/lần). Nếu hệ thống xử lý hàng nghìn lượt tra cứu/giây, độ trễ tăng tuyến tính theo quy mô kho.
- **Binary Search ($O(\log n)$):** Nhanh hơn nhiều ở truy vấn (~0.0022 ms ở 100.000 sản phẩm), **nhưng** đòi hỏi mảng luôn được sắp xếp theo SKU. Mỗi khi thêm hoặc xóa một sản phẩm ở giữa mảng, chi phí dịch chuyển phần tử vẫn là $O(n)$.

## 3. Lý do lựa chọn Hash Table (`ProductHashTable`)

`ProductHashTable` giải quyết đồng thời cả tốc độ tra cứu lẫn thêm/xóa linh hoạt:

- **Tra cứu (`get`):** $O(1)$ trung bình — tính thẳng chỉ số bucket từ SKU mà không cần duyệt danh sách.
- **Thêm / Cập nhật / Xóa (`put`, `update`, `remove`):** $O(1)$ trung bình (amortized), không cần duy trì mảng sắp xếp.
- Đóng vai trò **chỉ mục chính duy nhất trong bộ nhớ (Single Source of Truth)** cho các đối tượng `Product`, tránh sao chép nhiều bản sao rời rạc giữa các module.

## 4. Cách hàm băm xác định bucket

Trong [ProductHashTable.java](ProductHashTable.java):

1. **Chuẩn hóa khóa:** `normalizeKey(sku) = sku.trim().toUpperCase()` (không phân biệt hoa/thường và khoảng trắng thừa).
2. **Hàm băm `djb2` 63-bit không âm:**
   ```java
   long hash = 5381L;
   for (int i = 0; i < key.length(); i++) {
       hash = ((hash << 5) + hash) + key.charAt(i); // hash * 33 + char
   }
   return hash & 0x7FFFFFFFFFFFFFFFL;
   ```
3. **Tính chỉ số bucket:** `bucketIndex = (int) (hash % capacity)`.

## 5. Collision và cách xử lý (Separate Chaining)

Vì tập mã SKU gần như vô hạn còn số lượng bucket là hữu hạn, hai SKU khác nhau có thể cho cùng `bucketIndex` (**hash collision**).

- **Giải pháp:** **Separate Chaining** — mỗi phần tử `buckets[idx]` là đầu một danh sách liên kết đơn (`Entry { key, value, next }`).
- **Lý do chọn Separate Chaining thay vì Open Addressing:**
  - Hệ thống có thao tác **xóa sản phẩm** (`remove`): Separate Chaining chỉ cần nối lại con trỏ `prev.next = current.next`, không cần quản lý ô đánh dấu `TOMBSTONE` làm suy giảm hiệu năng tra cứu về lâu dài.
  - Dễ trực quan hóa chuỗi va chạm (`collision chain`) và thống kê `maxChainLength`, `avgNonEmptyChainLength`, `chainDistribution`.

## 6. Load Factor, Rehash và Tối ưu Prime Capacity

- **Load factor:** $\alpha = \text{size} / \text{capacity}$.
- **Khi nào rehash:** Trước khi chèn phần tử mới, nếu `(size + 1) / capacity > 0.75`, bảng tự động mở rộng lên số nguyên tố tiếp theo `nextPrime(capacity * 2 + 1)` và phân bố lại toàn bộ node.
- **Vì sao rehash tốn $O(n)$ nhưng `put` vẫn $O(1)$ amortized:** Mỗi lần rehash phải duyệt toàn bộ $n$ phần tử hiện có để tính lại `hash % newCapacity` → tốn $O(n)$. Tuy nhiên dung lượng tăng gấp đôi mỗi lần nên tần suất rehash giảm theo hàm mũ; tổng chi phí rehash cho $n$ lần chèn xấp xỉ $2n \Rightarrow O(1)$ trung bình mỗi lần chèn.
- **Tối ưu thực nghiệm phát hiện được:** Ban đầu dùng `newCap = oldCap * 2 + 1` sinh ra các bội số của `3` và `5` (ví dụ `34.815`). Vì hàm băm `djb2` nhân với `33 = 3 × 11`, dung lượng chia hết cho 3 gây tụ cụm khóa mạnh (**7.291 collision**, `maxChain = 10` ở $N = 10.000$). Khi chuyển sang chọn **số nguyên tố tiếp theo (`nextPrime`)**, dung lượng `21.911` giảm va chạm xuống chỉ còn **1.063** (giảm **85.4%**) và `maxChain` giảm từ **10** xuống còn **2**.

## 7. Tính nhất quán giữa Hash Table, AVL Tree và Min Heap

StockFlow dùng chung **một tham chiếu `Product` duy nhất** cho mỗi mã SKU trong bộ nhớ, điều phối qua `InventoryService` (M4) và kiểm tra bằng [DataConsistencyChecker.java](DataConsistencyChecker.java) (M1):

| Thao tác | Đồng bộ dữ liệu | Thành viên phối hợp |
| --- | --- | --- |
| Thêm sản phẩm | Validate → `HashTable.put` → `AVL.insert` → `MinHeap.insert` → Lưu CSV | M1 + M2 + M4 |
| Sửa giá | Tìm SKU → `AVL.delete(oldPrice, sku)` → đổi giá → `AVL.insert` → Lưu CSV | M1 + M2 + M4 |
| Xóa sản phẩm | Xóa khỏi `HashTable`, `AVL`, `MinHeap`; giữ lịch sử `transactions.csv` | M1 + M2 + M3 + M4 |
| Nhập / Xuất | Cập nhật `stock` → `MinHeap.update` → ghi `Transaction` + `Stack.push` → Lưu CSV | M1 + M3 + M4 |
| Undo | Kiểm tra hợp lệ → khôi phục `stock` → `MinHeap.update` → đánh dấu `UNDONE` → `Stack.pop` | M3 + M4 |
| Giao dịch lỗi / I/O lỗi | Từ chối trước khi sửa hoặc rollback trạng thái bộ nhớ; không cập nhật nửa chừng | M1 + M3 + M4 |
| Khởi động lại | Đọc `products.csv` & `transactions.csv`, tái tạo đồng bộ cả 4 cấu trúc | M1 + M3 + M4 |

`DataConsistencyChecker.verifyAll(...)` kiểm chứng: (1) số lượng phần tử bằng nhau giữa 3 cấu trúc, (2) không có nút mồ côi trong AVL, (3) cùng tham chiếu `Product` và đúng thứ tự giá tăng dần, (4) gốc `MinHeap` khớp đúng sản phẩm tồn kho nhỏ nhất trong `HashTable`.

## 8. Kết quả Benchmark thực tế (`npm run benchmark:m1`)

Đo trực tiếp trên JVM Java 17 (có warmup, `System.nanoTime()`, 40 vòng lặp/cấu hình, tách riêng thời gian Build/Sort với thời gian truy vấn):

### 8.1. Linear Search vs Binary Search vs Custom Hash Table (ms)

| N | Linear Hit | Binary Hit | Hash Hit | Linear Miss | Binary Miss | Hash Miss | Hash Build | Binary Sort | MaxChain |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 100 | 0.003223 | 0.003558 | **0.002560** | 0.003363 | 0.002705 | **0.001965** | 28.11 | 6.46 | 2 |
| 1.000 | 0.012848 | 0.002610 | **0.000700** | 0.016210 | 0.000695 | **0.000205** | 1.46 | 0.76 | 4 |
| 10.000 | 0.061738 | 0.001553 | **0.000625** | 0.088220 | 0.000778 | **0.000318** | 7.05 | 2.26 | 2 |
| 100.000 | 0.940173 | 0.002193 | **0.000513** | 2.775973 | 0.000920 | **0.000433** | 33.05 | 8.83 | 3 |

*Nhận xét:* Ở 100.000 sản phẩm, `ProductHashTable` nhanh hơn **~1.833 lần** so với Linear Search (Hit) và **~6.411 lần** (Miss), đồng thời nhanh hơn **~4.3 lần** so với Binary Search mà không cần giữ mảng sắp xếp.

### 8.2. Ảnh hưởng của ngưỡng Load Factor (N = 10.000)

| Ngưỡng LF | Capacity | LF thực tế | Số Rehash | Collisions | MaxChain | Hit (ms) | Miss (ms) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 0.50 | 21.911 | 0.4564 | 10 | 1.063 | 2 | 0.000412 | 0.000175 |
| 0.75 | 21.911 | 0.4564 | 10 | 1.063 | 2 | 0.000509 | 0.000233 |
| 1.50 | 10.949 | 0.9133 | 9 | 2.056 | 3 | 0.000301 | 0.000161 |
| 3.00 | 5.471 | 1.8278 | 8 | 4.821 | 5 | 0.000327 | 0.000169 |

*Nhận xét:* Ngưỡng LF thấp (0.50–0.75) tốn bộ nhớ gấp 2–4 lần nhưng giữ chuỗi va chạm ngắn (`MaxChain = 2`); ngưỡng cao (3.00) tiết kiệm bộ nhớ nhưng số va chạm tăng gấp **4.5 lần**. Mức **0.75** là điểm cân bằng chuẩn giữa RAM và tốc độ.

### 8.3. Ảnh hưởng của phân bố khóa (N = 1.024) — Chứng minh Worst-case $O(n)$

| Phân bố khóa | Bucket dùng | Collisions | MaxChain | Hit (ms) |
| --- | --- | --- | --- | --- |
| Uniform SKU (`SF-000001..`) | 1.019 | 5 | 2 | 0.000558 |
| Common Prefix (`VN-HCMUTE-...`) | 1.020 | 4 | 2 | 0.000280 |
| **Adversarial djb2 Collision (`0Q`/`10`)** | **1** | **1.023** | **1.024** | **0.005375** |

*Giải thích:* Trong `djb2`, cặp ký tự `'0Q'` ($48 \times 33 + 81 = 1665$) và `'10'` ($49 \times 33 + 48 = 1665$) cho cùng giá trị băm. Tổ hợp 10 cặp tạo ra 1.024 SKU khác nhau nhưng dồn toàn bộ vào **1 bucket duy nhất**, khiến bảng băm suy biến thành danh sách liên kết độ dài $n$ ($O(n)$) và chậm hơn **~10–19 lần**.

## 9. Ưu điểm, hạn chế và sự đánh đổi (Trade-offs)

- **Ưu điểm:** Tra cứu, thêm, xóa $O(1)$ trung bình; dễ mở rộng; hỗ trợ kiểm tra trùng SKU tức thì.
- **Hạn chế:** Không hỗ trợ truy vấn khoảng giá (đó là lý do cần **AVL Tree** của M2) và không tự duy trì thứ tự tồn kho nhỏ nhất (cần **Min Heap** của M4); có nguy cơ suy biến $O(n)$ nếu gặp khóa đối kháng cố tình trùng hash.
- **Đánh đổi bộ nhớ ↔ tốc độ:** Giữ load factor $\le 0.75$ nghĩa là luôn chừa tối thiểu ~25% bucket trống để đổi lấy thời gian tra cứu $O(1)$.

## 10. Câu hỏi giảng viên có thể đặt ra

1. **Vì sao Hash Table có độ phức tạp trung bình $O(1)$ nhưng xấu nhất lại là $O(n)$?**
   → Trung bình mỗi bucket chứa $\alpha \le 0.75$ phần tử nên chỉ cần ~1 phép so sánh. Xấu nhất khi mọi khóa có cùng giá trị băm (như ví dụ `'0Q'`/`'10'` trong benchmark), toàn bộ $n$ phần tử nằm trên 1 chuỗi liên kết → duyệt $O(n)$.
2. **Tại sao chọn ngưỡng load factor `0.75` và chọn capacity là số nguyên tố?**
   → `0.75` cân bằng giữa bộ nhớ dư và độ dài chuỗi; capacity nguyên tố nguyên tố cùng nhau với hệ số nhân `33` của `djb2`, giảm collision thực nghiệm 85.4%.
3. **Vì sao rehash tốn $O(n)$ nhưng độ phức tạp thêm phần tử vẫn gọi là $O(1)$ amortized?**
   → Vì capacity tăng theo cấp số nhân (~2x), nên sau $n$ lần chèn tổng số nút từng bị di chuyển khi rehash chỉ là $\approx 1 + 2 + 4 + \dots + n < 2n$, chia đều cho $n$ thao tác là $< 2$ bước/thao tác.
4. **Nếu sản phẩm được sửa giá ở M1/M4 mà không gọi M2 xóa nút cũ trên AVL thì chuyện gì xảy ra?**
   → Cây AVL sẽ còn nút ở vị trí giá cũ hoặc sai thứ tự BST; `DataConsistencyChecker` sẽ phát hiện sai lệch ngay.
5. **Tại sao không dùng Hash Table thay cho cả AVL và Min Heap?**
   → Hash Table không duy trì thứ tự khóa nên tìm khoảng giá hay tìm tồn kho nhỏ nhất trên Hash Table đều phải duyệt toàn bộ $O(n)$.

---

## Kịch bản Demo nhanh của M1 (3–4 phút)

1. **Mở trang Trực quan DSA → Tab Hash Table (M1):**
   - Nhập một sản phẩm mới (ví dụ `SF-DEMO-M1`) → chỉ ra `hashValue`, `bucketIndex = hash % capacity`, số phép so sánh = `1`.
   - Bấm **"Xem trước & sau Rehash"**: chỉ ra 2 khóa `SF-0Q0Q` và `SF-100Q` cố ý va chạm vào cùng bucket (collision chain), sau đó khi thêm sản phẩm thứ 4 (`SF-HUB7`), hệ số tải vượt `0.75` nên bảng tự động rehash từ `capacity = 4` lên `capacity = 11` (số nguyên tố).
2. **Mở trang Hiệu năng → Tab "Chuyên sâu M1: Linear vs Binary vs Hash Table":**
   - Bấm chạy đo trực tiếp (hoặc chạy `npm run benchmark:m1` trên terminal) cho 100 → 100.000 sản phẩm; chỉ vào hàng **100.000 SP** (~0.0005 ms vs ~0.94 ms Linear) và hàng **Adversarial djb2 Collision** (`MaxChain = 1024`) để minh họa trường hợp xấu nhất.
3. **Minh họa tính nhất quán dữ liệu:**
   - Vào **Sản phẩm**, sửa giá của `SF-DEMO-M1` → chuyển sang tab **Tìm khoảng giá (AVL)** để chứng minh sản phẩm xuất hiện ở khoảng giá mới và không còn ở khoảng giá cũ.
   - Vào **Nhập / Xuất kho**, xuất hàng gần hết → vào **Cảnh báo tồn kho (Min Heap)** xác nhận tồn kho cập nhật đồng bộ.
   - Chạy `npm run backend:test` (chứng minh 7 test M1 gồm bài test 100.000 sản phẩm và 4 bài test nhất quán `IntegrationTest` đều PASS).
