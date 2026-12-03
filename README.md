<div align="center">
  <img src="docs/assets/banner.svg" alt="StockFlow" width="850">
  <h1>Hệ thống quản lý kho hàng</h1>
  <p>Cấu trúc dữ liệu và giải thuật · HCMUTE</p>
  <p><strong>GVHD: Lê Quang Thái</strong></p>
  <p>
    <img src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white" alt="Java 17">
    <img src="https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black" alt="React 19">
    <img src="https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white" alt="TypeScript 5">
    <img src="https://img.shields.io/badge/Storage-CSV%20UTF--8-2E7D32" alt="CSV UTF-8">
  </p>
</div>

## Thành viên nhóm

| MSSV | Họ và tên | Phụ trách | Mô-đun |
| --- | --- | --- | --- |
| 24133903 | Huỳnh Trung Nghĩa | Quản lý sản phẩm, tính nhất quán dữ liệu và hiệu năng | [M1](backend/members/m1-trung-nghia/) |
| 25110210 | Huỳnh Thanh Huy | Cây AVL và tìm kiếm theo khoảng giá | [M2](backend/members/m2-thanh-huy/) |
| 25110211 | Lê Quang Huy | Giao dịch, hoàn tác bằng ngăn xếp và doanh thu | [M3](backend/members/m3-quang-huy/) |
| 25110244 | Phùng Anh Khôi | Min Heap, cảnh báo và kiểm thử tích hợp | [M4](backend/members/m4-anh-khoi/) |

## Tổng quan

**StockFlow** là hệ thống quản lý kho chạy cục bộ trên nền web. Backend được xây dựng bằng **Java 17**, frontend dùng **React + TypeScript**, còn dữ liệu được lưu bền vững trong các tệp CSV UTF-8. Các nghiệp vụ quản lý kho vận hành trên bốn cấu trúc dữ liệu tự cài đặt: **bảng băm**, **cây AVL**, **Min Heap** và **ngăn xếp**; `InventoryService` điều phối việc cập nhật đồng bộ giữa chúng.

## Quy trình hoạt động

<div align="center">
  <img src="docs/assets/pipeline.svg" alt="Quy trình hoạt động của StockFlow" width="960">
</div>

## Chức năng chính

- **Quản lý sản phẩm (F01):** Thêm, cập nhật, xóa và liệt kê sản phẩm; kiểm tra SKU duy nhất, xác thực dữ liệu đầu vào và lưu CSV UTF-8.
- **Tra cứu SKU chính xác (F02):** Tra cứu trung bình trong $O(1)$ bằng bảng băm Separate Chaining tự cài đặt, có theo dõi va chạm và tự mở rộng bảng.
- **Tìm kiếm theo khoảng giá (F03):** Cây AVL tự cài đặt với khóa `(price, sku)`, trả kết quả theo giá tăng dần và cắt tỉa nhánh để đạt $O(\log n + k)$.
- **Nhập kho, xuất kho và lịch sử giao dịch (F04, F05):** Không cho phép tồn kho âm, ghi CSV nguyên tử và lưu lịch sử giao dịch kèm dữ liệu tại thời điểm phát sinh.
- **Cảnh báo tồn kho thấp (F06):** Min Heap tự cài đặt hỗ trợ lấy Top K sản phẩm có tồn thấp; cảnh báo riêng sản phẩm hết hàng (`stock == 0`) và ngưỡng `reorderLevel`.
- **Báo cáo doanh thu (F07):** Tính doanh thu gộp theo ngày và tháng từ giao dịch `OUT` đang hiệu lực, dựa trên giá tại thời điểm giao dịch; đồng thời tính giá trị tồn kho.
- **Hoàn tác giao dịch (F08):** Ngăn xếp LIFO tự cài đặt hoàn tác giao dịch gần nhất, cập nhật tồn kho, heap và doanh thu, rồi đánh dấu bản ghi là `UNDONE`.
- **Trực quan hóa DSA và đo hiệu năng:** Hiển thị tương tác bốn cấu trúc dữ liệu và đo benchmark sau khi làm nóng JVM với quy mô từ 100 đến 100.000 sản phẩm.

## Các cấu trúc dữ liệu

| Cấu trúc dữ liệu | Phụ trách | Thao tác chính và độ phức tạp |
| --- | --- | --- |
| `ProductHashTable` | M1 | `get` / `put` / `remove`: trung bình $O(1)$ (Separate Chaining, mở rộng bảng khi hệ số tải đạt `0.75`) |
| `PriceAVLTree` | M2 | `insert` / `delete` / `updatePrice`: $O(\log n)$; `rangeSearch`: $O(\log n + k)$ |
| `TransactionStack` | M3 | `push` / `pop` / `peek`: $O(1)$ trong trường hợp xấu nhất (ngăn xếp LIFO liên kết bằng nút) |
| `StockMinHeap` | M4 | `peek`: $O(1)$; `insert` / `update` / `remove`: $O(\log n)$ nhờ `SkuIndexMap` tự cài đặt; `getTopK`: $O(k \log k)$ |

> Phần giải thích thuật toán, chứng minh và ghi chú bảo vệ được trình bày trong [tài liệu thiết kế](docs/DESIGN.md) và mã nguồn từng mô-đun.

## Cấu trúc dự án

```text
stockflow-dsa/
  backend/
    app/                  # StockFlowServer (JDK HttpServer) và DemoCli
    members/
      m1-trung-nghia/     # ProductHashTable, ProductCsvStorage, ProductService, demo và kiểm thử
      m2-thanh-huy/       # PriceAVLTree, demo và kiểm thử
      m3-quang-huy/       # TransactionStack, TransactionService, RevenueService, demo và kiểm thử
      m4-anh-khoi/        # StockMinHeap, AlertService, InventoryService, demo và kiểm thử
    shared/               # Product, Transaction, CsvUtils, JsonUtils, DataGenerator
    data/
      sample/             # 10.000 sản phẩm, giao dịch mô phỏng và bộ demo-small/
      local/              # CSV dùng khi chạy (được Git bỏ qua)
    benchmark/            # BenchmarkService và BenchmarkCli (100..100.000 sản phẩm)
    tests/                # IntegrationTest và TestRunner
    pom.xml               # Cấu hình Maven (tùy chọn; có thể biên dịch độc lập bằng javac)
  frontend/               # React 19, TypeScript, Vite, Tailwind CSS 4 và Recharts
  scripts/                # stockflow.mjs (build/dev/test/demo) và check-bridge.mjs
  docs/                   # DESIGN.md, TASKS.md, REFERENCES.md và hình minh họa
  package.json
```

## Cài đặt và chạy (Windows PowerShell)

### 1. Yêu cầu cài đặt

1. Cài **JDK 17 trở lên** (Oracle JDK, Adoptium Temurin hoặc OpenJDK), sau đó kiểm tra:
   ```powershell
   java -version
   javac -version
   ```
2. *(Tùy chọn)* Có thể dùng Maven qua `backend/pom.xml`, nhưng **không bắt buộc**. Dự án biên dịch trực tiếp bằng `javac --release 17` và không cần JAR bên ngoài.
3. Cài **Node.js 22 trở lên** để chạy frontend React + Vite và các tập lệnh hỗ trợ:
   ```powershell
   node -v
   npm -v
   ```

### 2. Cài đặt và khởi chạy

```powershell
# 1. Biên dịch backend Java 17 và cài các gói frontend
npm run setup

# 2. Chạy Java API (127.0.0.1:8080) cùng React frontend (localhost:5173)
npm run dev
```

Nhấn `Ctrl+C` để dừng các tiến trình.

- **Ứng dụng web:** Mở địa chỉ Vite hiển thị trong terminal (mặc định `http://localhost:5173`).
- **Kiểm tra API:**
  ```powershell
  Invoke-RestMethod http://127.0.0.1:8080/api/health
  ```

### 3. Các lệnh sử dụng

| Lệnh | Mô tả |
| --- | --- |
| `npm run setup` | Kiểm tra JDK 17, biên dịch backend Java và cài gói trong `frontend/` |
| `npm run dev` | Biên dịch và chạy Java API cùng React frontend |
| `npm run backend:build` | Biên dịch mã nguồn Java 17 vào `backend/build/classes` |
| `npm run backend:start` | Chạy riêng HTTP API Java 17 tại `127.0.0.1:8080` |
| `npm run backend:test` | Chạy kiểm thử đơn vị của 4 thành viên và `IntegrationTest` |
| `npm run backend:benchmark` | Chạy benchmark CLI sau khi làm nóng JVM (100 / 1.000 / 10.000 / 100.000 mục) |
| `npm run benchmark:m1` | Đo sâu Hash Table của M1 (Linear, Binary, Hash, hệ số tải và phân bố khóa) |
| `npm run frontend:dev` | Chỉ chạy máy chủ phát triển React |
| `npm run frontend:build` | Tạo bản build frontend để triển khai |
| `npm run check:bridge` | Kiểm tra hợp đồng HTTP/JSON, demo của 4 thành viên và xử lý đồng thời |
| `npm run demo -- <m1\|m2\|m3\|m4>` | Chạy demo dòng lệnh của từng thành viên |

### 4. Chạy backend không cần npm (chỉ dùng JDK 17)

```powershell
New-Item -ItemType Directory -Force backend\build\classes | Out-Null
$files = Get-ChildItem -Path backend\shared,backend\members,backend\benchmark,backend\app,backend\tests -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -d backend\build\classes $files
java "-Dfile.encoding=UTF-8" -cp backend\build\classes stockflow.app.StockFlowServer 8080
```

### 5. Một số lỗi thường gặp

- **Cổng `8080` đang được sử dụng:** Dừng tiến trình đang chiếm cổng hoặc chạy `java -cp backend\build\classes stockflow.app.StockFlowServer 8081`; nếu đổi cổng, cập nhật proxy trong `frontend/vite.config.ts`.
- **Thiếu `frontend/node_modules`:** Chạy `npm --prefix frontend install` hoặc `npm run setup`.
- **PowerShell báo lỗi với `-Dfile.encoding=UTF-8`:** Đặt tùy chọn này trong dấu ngoặc kép: `"-Dfile.encoding=UTF-8"`.

## Tài liệu và tham khảo

- [Tài liệu thiết kế hệ thống](docs/DESIGN.md)
- [Phân công công việc và các mốc tiến độ](docs/TASKS.md)
- [Tài liệu tham khảo và liêm chính học thuật](docs/REFERENCES.md)
- [Bộ dữ liệu mẫu](backend/data/sample/)
