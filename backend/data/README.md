# Dữ liệu StockFlow

Trong thư mục này, **chỉ `README.md` được đưa lên Git**. CSV mẫu, dữ liệu làm việc và bản sao lưu đều được bỏ qua bằng `.gitignore`.

## Bộ mẫu mô phỏng tiếng Việt

Bộ mặc định được sinh bằng Java với seed cố định, không cần kết nối mạng:

- `sample/`: 10.000 sản phẩm, 120 giao dịch nhập/xuất.
- `sample/demo-small/`: 24 sản phẩm, 16 giao dịch, phù hợp trình bày cấu trúc.
- `local/`: bản làm việc của ứng dụng; được giữ khi khởi động lại.

Tên hàng và danh mục bằng tiếng Việt, chẳng hạn **Chuột không dây**, **Bàn phím cơ**, **Bình nước inox**, **Điện tử**, **Gia dụng**, **Văn phòng**. SKU có dạng `SF-000001`. Tên mẫu được đánh số để có các SKU riêng phục vụ thử nghiệm quy mô lớn.

**Toàn bộ tên mẫu, giá, số tồn, ngưỡng cảnh báo và giao dịch là mô phỏng phục vụ học tập.** Không dùng các số liệu này để kết luận về thị trường hay hoạt động của doanh nghiệp. `DataGenerator` dùng seed `20260909` cho sản phẩm, `20260910` cho giao dịch; các giao dịch cập nhật tồn tuần tự rồi mới ghi cặp CSV cuối cùng.

Đã khảo sát [Vietnamese E-commerce Dataset](https://github.com/phuonglt26/Vietnamese-E-commerce-Dataset) và [Tiki Data Analysis](https://github.com/phamkhoa18/tiki-data-analysis). Nguồn thứ nhất chứa dữ liệu đánh giá cảm xúc; nguồn Tiki có danh mục sản phẩm nhưng không có tồn kho và lịch sử nhập/xuất theo schema đề tài. **Bộ mặc định không sao chép dữ liệu từ hai nguồn này.**

## Tạo lại mẫu

`npm run dev` và máy chủ Java tự tạo các bộ mẫu mặc định còn thiếu. Chúng **không ghi đè dữ liệu làm việc đang có**.

Muốn chủ động tạo mới CSV mẫu:

```powershell
npm run data:generate
```

Lệnh này ghi lại `sample/` và `sample/demo-small/`, **không thay đổi `local/`**. Có thể ghi ra thư mục khác để so sánh:

```powershell
npm run data:generate -- backend/build/vietnamese-sample
```

Không có npm, sau khi biên dịch Java:

```powershell
java '-Dfile.encoding=UTF-8' -cp backend/build/classes stockflow.shared.DataGenerator --vietnamese backend/data/sample
```

Để dùng bộ nhỏ khi chạy demo, đặt biến môi trường trước khi chạy:

```powershell
$env:STOCKFLOW_SAMPLE_PATH = 'backend/data/sample/demo-small'
$env:STOCKFLOW_WORK_PATH = 'backend/data/local-demo'
npm run backend:start
```

Tạo mẫu trước bằng `npm run data:generate` nếu chưa có CSV. Đổi `STOCKFLOW_SAMPLE_PATH` không thay thế dữ liệu làm việc đã tồn tại. Dùng thư mục làm việc mới hoặc sao lưu rồi đặt lại ở trang **Hệ thống**. Chức năng đặt lại thay dữ liệu làm việc bằng bộ mẫu đã chọn.

## Định dạng CSV

CSV UTF-8 theo RFC 4180, đọc được tiếng Việt có dấu, dấu phẩy và dấu ngoặc kép.

- `products.csv`: `sku,name,category,price,stock,reorderLevel,createdAt,updatedAt`.
- `transactions.csv`: `id,sku,productName,type,quantity,unitPrice,totalAmount,stockBefore,stockAfter,createdAt,note,status`.
- Giá là số nguyên VND; tồn kho không âm; `reorderLevel` là ngưỡng riêng từng sản phẩm.
- Tên và đơn giá giao dịch được lưu tại thời điểm phát sinh. Doanh thu chỉ cộng giao dịch `OUT` còn `ACTIVE`.
- SKU đã có lịch sử không được dùng lại sau khi xóa sản phẩm, để tránh hoàn tác nhầm sang một mặt hàng mới.

Ứng dụng chuẩn bị cả hai CSV trước khi thay dữ liệu hiện hành và phục hồi file sản phẩm nếu ghi lịch sử gặp lỗi I/O. Đây là lưu trữ file cục bộ; việc mất điện hoặc dừng tiến trình giữa hai lần thay file chưa có cơ chế phục hồi giao dịch như cơ sở dữ liệu. Nên sao lưu dữ liệu làm việc trước các lần demo quan trọng.

## Bộ dữ liệu tiếng Anh trước đây

Bộ cũ chuyển từ repository tham khảo, bắt nguồn từ [Global E-Commerce Dataset của Akram Belhadi](https://www.kaggle.com/datasets/akrambelha/global-e-commerce-dataset-1m-records-20242026), được ghi nhận với giấy phép Apache 2.0. Trích dẫn được giữ trong [REFERENCES.md](../../docs/REFERENCES.md). Bộ tiếng Việt hiện tại được sinh độc lập, không phải bản dịch hay dữ liệu thực trích từ Kaggle.

CSV đã từng được theo dõi trong lịch sử Git cũ. Quy tắc hiện tại gỡ chúng khỏi nhánh `main`, không viết lại lịch sử commit trước đó.
