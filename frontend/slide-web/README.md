# Slide web bảo vệ đồ án StockFlow

12 slide chính và 6 trang phụ lục (P1 đến P6), làm bằng React, TypeScript và Vite. Phụ lục chỉ mở khi được hỏi, không tính vào 12 trang.

## Chạy

```bash
cd frontend/slide-web
npm install
npm run dev       # http://localhost:5210
npm run build     # kiểm tra kiểu và tạo thư mục dist
npm run preview   # xem bản dist tại http://localhost:5211
```

`dist` là trang tĩnh, dùng đường dẫn tương đối nên đặt ở máy chủ nào cũng được. Khi không có mạng, chạy `npm run preview` để trình bày từ máy.

Bản đang chạy: <https://stockflow-nhom10.vercel.app>. Đưa bản mới lên: `npx vercel deploy --prod --project stockflow-nhom10`.

## Phím tắt

| Phím | Tác dụng |
| --- | --- |
| → / PgDn / Space | Phần tiếp theo, hết phần thì sang slide sau |
| ← / PgUp | Quay lại |
| Shift → / Shift ← | Nhảy hẳn một slide |
| 1 đến 4 | Chọn phần trong slide hoặc mốc demo |
| ↑ / ↓ | Lùi, tới từng bước của mô hình (với video là 3 giây) |
| P, R, Z | Phát hoặc dừng, chạy lại, phóng lớn mã nguồn hoặc video |
| O, F, B, H | Tổng quan, toàn màn hình, màn đen, bảng phím tắt |
| N, S | Ghi chú trên màn hình này, cửa sổ người nói có đồng hồ |

Mỗi phần có địa chỉ riêng, ví dụ `#slides/7/2` là slide 7 phần 2, `#slides/p1` là trang phụ lục đầu.

## Sửa ở đâu

| Cần sửa | Tệp |
| --- | --- |
| Tiêu đề, thứ tự, thời lượng, ghi chú, câu hỏi dự kiến, địa chỉ demo trực tiếp | `src/deck/slides.tsx` |
| Nội dung bìa, bài toán, kiến trúc, số đo, kết luận | `src/deck/bodies.tsx` |
| Phụ lục | `src/deck/appendix.tsx` |
| Các bước và lời giải thích của mô hình | `src/algo/hash.ts`, `avl.ts`, `stack.ts`, `heap.ts`, `system.ts` |
| Màu, chữ, bố cục | `src/styles.css`, các biến ở đầu tệp |
| Thời điểm của mốc demo | `src/generated/demo.json`, trường `t` tính bằng giây |
| Video và ảnh dự phòng | `public/demo/` |

### Mã nguồn trên slide

Các đoạn mã được trích nguyên văn từ tệp `.java`, giữ đúng số dòng. Khi mã Java thay đổi, chạy:

```bash
npm run code                     # trích lại vào src/generated/code.json
node scripts/verify-model.mjs    # so mô hình với dữ liệu chụp từ backend Java
```

Nếu số dòng đã lệch, `npm run code` dừng và báo đoạn cần cập nhật trong `scripts/extract-code.mjs`.

## Slide, nguồn và thời lượng

Thứ tự: bìa, demo, rồi mới tới cấu trúc, thuật toán, đánh giá. Đổi thứ tự bằng cách chuyển khối trong mảng `SLIDES`, sửa lại `id` cho liên tiếp và chụp lại `public/thumbs/`.

Tổng 9 phút 40 giây, chừa 20 giây cho 10 phút trình bày. Người nói và thời lượng là gợi ý theo phân công; sửa trong `src/deck/slides.tsx`. Ý chính để nói nằm trong ghi chú (phím N).

| Slide | Tiêu đề | Người nói | Thời lượng | Nguồn |
| --- | --- | --- | --- | --- |
| 1 | StockFlow | Huỳnh Trung Nghĩa | 15 giây | Trang bìa báo cáo |
| 2 | Demo: một ca làm ở kho | Lê Quang Huy | 60 giây | Mục 4.1, Hình 4.1, 4.2, 4.3, A.2, A.3. Quay từ hệ thống thật, kho 10.000 sản phẩm |
| 3 | Demo: nhìn vào bên trong | Huỳnh Thanh Huy | 50 giây | Mục 4.1, Hình 4.4, A.5 đến A.9. Quay từ hệ thống thật |
| 4 | Cùng một kho, bốn câu hỏi khác nhau | Huỳnh Trung Nghĩa | 35 giây | Mục 1.1, 1.2, Bảng 1.1, bộ minh họa 24 sản phẩm |
| 5 | Một lần xuất kho đi qua ba tầng | Phùng Anh Khôi | 40 giây | Mục 1.3, Hình 1.1, Hình 3.4, actions.java dòng 126 đến 151 |
| 6 | Một sản phẩm, ba chỉ mục | Huỳnh Trung Nghĩa | 35 giây | Mục 2.5, Hình 2.4, Bảng 2.1, actions.java dòng 63 đến 79 |
| 7 | Bảng băm: từ mã hàng tới đúng ô | Huỳnh Trung Nghĩa | 80 giây | Mục 2.1, 3.1, Hình 2.1, 3.1, hash.java dòng 37 đến 47, 55 đến 67, 96 đến 112, 139 đến 155 |
| 8 | Cây AVL: cân bằng để tìm khoảng giá | Huỳnh Thanh Huy | 75 giây | Mục 2.2, 3.2, Hình 3.2, 3.3, avl.java dòng 67 đến 86, 89 đến 111, 209 đến 223 |
| 9 | Ngăn xếp: hoàn tác giao dịch mới nhất | Lê Quang Huy | 60 giây | Mục 2.4, 3.4, Hình 2.3, Bảng 3.2, stack.java dòng 10 đến 18 và 23 đến 41, transactions.java |
| 10 | Min Heap: tồn thấp nhất ở gốc | Phùng Anh Khôi | 70 giây | Mục 2.3, 3.3, Hình 2.2, Bảng 3.1, heap.java dòng 133 đến 142 và 145 đến 162, alerts.java dòng 20 đến 50 |
| 11 | Số đo có khớp với Big-O không? | Huỳnh Thanh Huy | 45 giây | Mục 4.3, 4.4, Bảng 4.2 đến 4.5, Hình 4.5, 4.6 |
| 12 | Kết luận và hỏi đáp | Huỳnh Trung Nghĩa | 15 giây | Mục 5.2, 5.3 |
| P1 | Độ phức tạp của các thao tác chính | Cả nhóm | Khi được hỏi | Bảng 3.3 |
| P2 | Vì sao không chọn cấu trúc khác? | Cả nhóm | Khi được hỏi | Bảng 2.2, Bảng 4.6 |
| P3 | Ghi an toàn hai tệp CSV | Huỳnh Trung Nghĩa, Lê Quang Huy | Khi được hỏi | Mục 3.5, Hình 3.5, inventory_csv.java dòng 81 đến 99 |
| P4 | Các quy tắc nghiệp vụ dễ bị hỏi | Cả nhóm | Khi được hỏi | Mục 3.3, 3.4, Bảng 3.2, Hình A.5 |
| P5 | 35 ca kiểm thử | Cả nhóm | Khi được hỏi | Bảng 4.1, Bảng B.1 |
| P6 | Phân công, nguồn tham khảo và sử dụng AI | Cả nhóm | Khi được hỏi | Bảng 5.1, Tài liệu tham khảo |

## Demo

- Hai video quay từ ứng dụng thật với kho 10.000 sản phẩm, chạy trên bản dữ liệu tách riêng.
- Số đo trong video là của lần quay đó. Số trên slide 11 lấy từ báo cáo, là trung vị của 5 lần chạy độc lập.
- Nút "Mở demo trực tiếp" trỏ tới `http://localhost:5173`, cần chạy `npm run dev` ở thư mục gốc trên máy trình bày.
