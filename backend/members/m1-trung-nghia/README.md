# M1 — Huỳnh Trung Nghĩa (24133903)

## Vai trò

Phụ trách **Core Product Management, Data Consistency & Performance Optimization** (F01, F02 + M1-01 đến M1-06):

- Tự cài đặt bảng băm nâng cao `ProductHashTable` (Separate Chaining, Prime Capacity Rehash, thống kê collision & phân bố độ dài chuỗi).
- Quản lý sản phẩm cốt lõi (`Product`, `ProductService`, `ProductCsvStorage`).
- Định nghĩa quy tắc dữ liệu sản phẩm và kiểm tra tính nhất quán liên cấu trúc (`DataConsistencyChecker`) phối hợp cùng M4 (`InventoryService`), M2 (`PriceAVLTree`) và M3 (`TransactionService`).
- Phân tích và tối ưu hiệu năng tra cứu: benchmark chuyên sâu `HashBenchmark` so sánh **Linear Search vs Binary Search vs Custom Hash Table** trên 100 → 100.000 sản phẩm, khảo sát Load Factor và phân bố khóa (kể cả trường hợp xấu nhất $O(n)$).

## Các file phụ trách

- [Product.java](../../shared/Product.java) — Mô hình `Product` dùng chung (giá tiền dùng `long` theo VND).
- [ProductHashTable.java](ProductHashTable.java) — Bảng băm Separate Chaining tự cài đặt (không dùng `java.util.HashMap`), mở rộng theo số nguyên tố (`nextPrime`), thống kê collision, `chainDistribution` và `lastRehash`.
- [ProductCsvStorage.java](ProductCsvStorage.java) — Đọc/ghi `products.csv` chuẩn UTF-8 RFC-4180, ghi atomic qua file tạm.
- [ProductService.java](ProductService.java) — Validate dữ liệu, kiểm tra trùng SKU, tra cứu và lọc sản phẩm.
- [DataConsistencyChecker.java](DataConsistencyChecker.java) — Kiểm tra bất biến sản phẩm và tính nhất quán giữa Hash Table (M1), AVL Tree (M2) và Min Heap (M4).
- [HashBenchmark.java](HashBenchmark.java) — Benchmark Linear vs Binary vs Hash Table (Hit/Miss, Build/Sort, Insert/Delete, Load Factor, Key Distribution).
- [M1Demo.java](M1Demo.java) — Demo độc lập & API `/api/demo/m1` (kèm minh họa trước/sau Rehash thực tế).
- [M1Test.java](M1Test.java) — 7 bộ unit test (gồm test quy mô 100.000 sản phẩm và cặp va chạm `djb2`).
- [PRESENTATION.md](PRESENTATION.md) — Nội dung thuyết trình, số liệu thực nghiệm và kịch bản demo bảo vệ cho M1.
- Giao diện liên quan: [products.tsx](../../../frontend/src/routes/products.tsx), [visualizer.tsx](../../../frontend/src/routes/visualizer.tsx) (tab Hash Table), [performance.tsx](../../../frontend/src/routes/performance.tsx) (tab Chuyên sâu M1).

## Độ phức tạp

| Thao tác | Trung bình | Xấu nhất | Ghi chú |
| --- | --- | --- | --- |
| `get(sku)` / `containsKey` | $O(1)$ | $O(n)$ | Xấu nhất khi mọi khóa va chạm vào cùng 1 bucket |
| `put` / `insertIfAbsent` | $O(1)$ amortized | $O(n)$ | $O(n)$ khi kích hoạt `rehash()` (ngưỡng `0.75`, chọn `nextPrime`) |
| `update(product)` / `remove(sku)` | $O(1)$ | $O(n)$ | Duyệt chuỗi liên kết đơn trong 1 bucket |
| `DataConsistencyChecker.verifyAll` | $O(n)$ | $O(n)$ | Đối chiếu toàn bộ phần tử giữa Hash Table, AVL và Min Heap |

## Cách chạy Demo, Test & Benchmark M1

```powershell
# Chạy demo M1 (gồm lookup trace & rehash trước/sau)
npm run demo -- m1

# Chạy benchmark chuyên sâu M1 (Linear vs Binary vs Hash Table, 100..100.000 SP)
npm run benchmark:m1

# Chạy unit test của M1 (sau khi build)
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend\build\classes stockflow.members.m1.M1Test
```

## Điểm cần nắm khi vấn đáp

Xem chi tiết 10 chủ đề thuyết trình, số liệu thực nghiệm và bộ câu hỏi vấn đáp tại [PRESENTATION.md](PRESENTATION.md).
