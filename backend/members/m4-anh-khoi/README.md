# M4 — Phùng Anh Khôi (25110244)

## Vai trò

Phụ trách **Stock Alerts, Min Heap & System Integration** (F06 + tích hợp toàn hệ thống): tự cài đặt `StockMinHeap`, dịch vụ cảnh báo `AlertService`, lớp điều phối đồng bộ `InventoryService`, HTTP API Server Java 17, khung giao diện chung và kiểm thử tích hợp.

## Các file phụ trách

- [StockMinHeap.java](StockMinHeap.java) — Binary Min Heap tự cài đặt kèm `SkuIndexMap` tự cài đặt (không dùng `PriorityQueue` hay `HashMap`).
- [AlertService.java](AlertService.java) — Phân tách rõ Top K tồn kho thấp nhất và cảnh báo hết hàng / chạm ngưỡng `reorderLevel`.
- [InventoryService.java](InventoryService.java) — Điểm điều phối trung tâm đồng bộ Hash Table, AVL Tree, Min Heap, Stack, CSV và khóa đọc/ghi đồng thời (`ReentrantReadWriteLock`).
- [M4Demo.java](M4Demo.java) và [M4Test.java](M4Test.java).
- Hạ tầng tích hợp: [StockFlowServer.java](../../app/StockFlowServer.java), [IntegrationTest.java](../../tests/IntegrationTest.java), [alerts.tsx](../../../frontend/src/routes/alerts.tsx), [index.tsx](../../../frontend/src/routes/index.tsx).

## Cấu trúc dữ liệu & Thuật toán

- **StockMinHeap:** Mảng động `Product[] heap` với quy ước nút cha nhỏ hơn hoặc bằng nút con theo `(stock ASC, sku ASC)`.
- **Ánh xạ chỉ số `SkuIndexMap`:** Bảng băm tự viết ánh xạ `SKU -> index trong mảng heap`, giúp thao tác `update(product)` và `remove(sku)` định vị phần tử trong $O(1)$ trung bình rồi `siftUp`/`siftDown` trong $O(\log n)$.
- **Top K không phá hủy (`getTopK(k)`):** Dùng một heap phụ kích thước tối đa `2k + 1` lưu chỉ số nút, bắt đầu từ gốc `0` và mở rộng con trái/phải. Đạt $O(k \log k)$ mà không làm mất hay sao chép toàn bộ heap chính.

## Độ phức tạp

| Thao tác | Thời gian | Ghi chú |
| --- | --- | --- |
| `peek()` | $O(1)$ | Lấy trực tiếp `heap[0]` |
| `insert(product)` | $O(\log n)$ | Amortized khi mở rộng mảng |
| `extractMin()` | $O(\log n)$ | Đưa phần tử cuối lên gốc rồi `siftDown` |
| `update(product)` / `remove(sku)` | $O(\log n)$ TB | Nhờ `SkuIndexMap` tra chỉ số $O(1)$ TB |
| `getTopK(k)` | $O(k \log k)$ | Không làm thay đổi heap chính |
| `buildThresholdAlerts()` | $O(n + a \log a)$ | Duyệt kiểm tra `stock <= reorderLevel` riêng từng sản phẩm |

## Cách chạy Demo & Test

```powershell
# Chạy demo M4 qua npm
npm run demo -- m4

# Chạy trực tiếp unit test của M4 và IntegrationTest
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend\build\classes stockflow.members.m4.M4Test
java "-Dfile.encoding=UTF-8" -cp backend\build\classes stockflow.tests.IntegrationTest
```

## Điểm cần nắm khi vấn đáp

1. Phân biệt rõ **Top K tồn kho thấp nhất** với **danh sách sản phẩm chạm ngưỡng `reorderLevel`**.
2. Giải thích cách `getTopK(k)` lấy được K sản phẩm nhỏ nhất trong $O(k \log k)$ mà không làm thay đổi Min Heap chính.
3. Tại sao cần `SkuIndexMap` bên trong `StockMinHeap`? Nếu không có thì `update()` tốn bao nhiêu thời gian?
4. Quy trình đồng bộ của `InventoryService` khi sửa giá, xuất kho và Undo diễn ra như thế nào để tránh lệch dữ liệu giữa 4 cấu trúc?
