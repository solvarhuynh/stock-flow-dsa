# M2 — Huỳnh Thanh Huy (25110210)

## Vai trò

Phụ trách **Search Engine & AVL Tree** (F03): tự cài đặt cây nhị phân tìm kiếm tự cân bằng `PriceAVLTree` để chỉ mục sản phẩm theo giá, tìm kiếm khoảng giá tăng dần và đồng bộ chỉ mục khi cập nhật giá.

## Các file phụ trách

- [PriceAVLTree.java](PriceAVLTree.java) — Cây AVL tự cài đặt (không dùng `TreeMap` hay `TreeSet`).
- [M2Demo.java](M2Demo.java) — Chương trình demo độc lập và API `/api/demo/m2`.
- [M2Test.java](M2Test.java) — Bộ unit test cho 4 phép xoay LL, RR, LR, RL, trùng giá, khoảng giá rỗng, cập nhật giá và tính cân bằng.
- Giao diện liên quan: [products.tsx](../../../frontend/src/routes/products.tsx) (tab Tìm khoảng giá AVL) và [visualizer.tsx](../../../frontend/src/routes/visualizer.tsx) (tab AVL Tree).

## Cấu trúc dữ liệu & Thuật toán

- **Khóa kết hợp (Composite Key):** `(price, sku)`. So sánh theo `price` trước; nếu nhiều sản phẩm cùng giá thì so sánh tiếp theo `sku` để đảm bảo mỗi nút là duy nhất và xóa đúng sản phẩm.
- **Cân bằng AVL:** Mỗi nút lưu `height`; hệ số cân bằng `BF = height(left) - height(right)` luôn thỏa `|BF| <= 1` nhờ 4 phép xoay `LL` (quay phải), `RR` (quay trái), `LR` (quay trái rồi phải), `RL` (quay phải rồi trái).
- **Truy vấn khoảng giá `rangeSearch(minPrice, maxPrice)`:** Duyệt trung thứ tự (In-order) có **cắt tỉa nhánh** — chỉ rẽ trái khi `node.price >= minPrice` và chỉ rẽ phải khi `node.price <= maxPrice`, nhờ đó trả về danh sách tăng dần mà không cần sắp xếp lại.
- **Cập nhật giá:** Xóa khóa `(oldPrice, sku)` trước khi đổi giá rồi chèn khóa `(newPrice, sku)` để không còn nút giá cũ.

## Độ phức tạp

| Thao tác | Thời gian | Ghi chú |
| --- | --- | --- |
| `insert(product)` | $O(\log n)$ | Tối đa 1 lần xoay đơn hoặc kép |
| `delete(price, sku)` | $O(\log n)$ | Tái cân bằng ngược lên gốc |
| `updatePrice(p, old, new)` | $O(\log n)$ | 1 lần `delete` + 1 lần `insert` |
| `rangeSearch(min, max)` | $O(\log n + k)$ | `k` là số sản phẩm khớp (chưa tính xuất JSON) |

## Cách chạy Demo & Test

```powershell
# Chạy demo M2 qua npm
npm run demo -- m2

# Chạy trực tiếp unit test của M2 (sau khi build)
npm run backend:build
java "-Dfile.encoding=UTF-8" -cp backend\build\classes stockflow.members.m2.M2Test
```

## Điểm cần nắm khi vấn đáp

1. So sánh 4 trường hợp mất cân bằng LL, RR, LR, RL và cách nhận biết qua Balance Factor.
2. Tại sao cần dùng khóa kết hợp `(price, sku)` thay vì chỉ dùng `price`?
3. Giải thích vì sao `rangeSearch` đạt $O(\log n + k)$ và chứng minh bằng chỉ số `visitedNodes` trên giao diện.
4. Điều gì xảy ra nếu sửa trực tiếp `product.setPrice(...)` mà quên xóa nút cũ khỏi cây AVL?
