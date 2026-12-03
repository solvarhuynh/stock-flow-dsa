<div align="center">
  <img src="docs/assets/banner.svg" alt="StockFlow — Quản lý kho hàng" width="850">
  <h1>Hệ thống quản lý kho hàng</h1>
  <p>Đề tài 09 · Cấu trúc dữ liệu và giải thuật · HCMUTE</p>
  <p><strong>GVHD: Lê Quang Thái</strong></p>
  <p>Java 17 · React 19 · TypeScript · CSV UTF-8</p>
</div>

StockFlow là ứng dụng quản lý kho chạy cục bộ, dùng **bảng băm, cây AVL, Min Heap và ngăn xếp tự cài đặt**. Giao diện tiếng Việt kết nối trực tiếp với backend Java, hỗ trợ cả thao tác kho và trình bày thuật toán khi bảo vệ đồ án.

![Giao diện tổng quan StockFlow với dữ liệu mô phỏng tiếng Việt](docs/assets/interface.png)

## Chạy nhanh

Cài **JDK 17 trở lên** và **Node.js 22.13+ thuộc dòng 22, hoặc bản LTS mới hơn tương thích Vite 8**. Kiểm tra `java -version`, `javac -version` và `node -v` trước khi chạy.

```powershell
git clone https://github.com/solvarhuynh/stock-flow-dsa.git
cd stock-flow-dsa
npm run setup
npm run dev
```

Mở **http://localhost:5173**. Backend chạy tại `127.0.0.1:8080`; kiểm tra bằng `http://127.0.0.1:8080/api/health`. Nhấn `Ctrl+C` trong terminal để dừng.

Lần chạy đầu, Java tự tạo bộ mẫu mô phỏng tiếng Việt nếu chưa có CSV, rồi sao chép sang dữ liệu làm việc. **Trong `backend/data/`, Git chỉ theo dõi README**; không cần tải tập dữ liệu bên ngoài. Dữ liệu làm việc được giữ sau khi khởi động lại. Xem [hướng dẫn dữ liệu](backend/data/README.md) trước khi tạo lại mẫu hoặc đặt lại kho.

## Thao tác và trình bày đồ án

- **Tổng quan:** xem tình trạng kho, doanh thu và các mặt hàng tồn thấp.
- **Sản phẩm:** thêm, sửa, xóa; tra SKU bằng bảng băm; tìm khoảng giá bằng AVL.
- **Nhập và xuất kho:** kiểm tra tồn trước khi xuất, ghi lịch sử, hoàn tác giao dịch mới nhất bằng Stack.
- **Cảnh báo:** phân biệt hết hàng, chạm ngưỡng và Top K tồn thấp bằng Min Heap.
- **Báo cáo:** doanh thu theo ngày/tháng từ giao dịch xuất đang hiệu lực, theo đơn giá lúc giao dịch; có nút in báo cáo. Doanh thu không phải lợi nhuận.
- **Phòng thực hành:** quan sát bốn cấu trúc từ Java; vùng thử nghiệm bảng băm tách khỏi kho thật.
- **Đo hiệu năng:** chạy phép đo thật trên JVM và so sánh với phương pháp cơ sở.

Bật **Chế độ bảo vệ → Bắt đầu trình diễn** để đi qua kịch bản demo. Các khung giải thích tự mở, nêu luồng xử lý và độ phức tạp. Tra cứu nhanh bằng `Ctrl+K`. Nên dùng bộ 24 sản phẩm khi giải thích cấu trúc và bộ 10.000 sản phẩm khi đánh giá hiệu năng.

## Thành viên nhóm

| MSSV | Họ và tên | Phạm vi phụ trách |
| --- | --- | --- |
| 24133903 | Huỳnh Trung Nghĩa | [M1: Sản phẩm, bảng băm, tính nhất quán và hiệu năng](backend/members/m1-trung-nghia/) |
| 25110210 | Huỳnh Thanh Huy | [M2: Cây AVL và tìm kiếm khoảng giá](backend/members/m2-thanh-huy/) |
| 25110211 | Lê Quang Huy | [M3: Giao dịch, Stack và doanh thu](backend/members/m3-quang-huy/) |
| 25110244 | Phùng Anh Khôi | [M4: Min Heap, cảnh báo và tích hợp](backend/members/m4-anh-khoi/) |

Đây là phân công mô-đun; các thay đổi có hỗ trợ AI được khai báo trong [tài liệu tham khảo](docs/REFERENCES.md).

## Cấu trúc dự án

```text
backend/
  app/          Máy chủ HTTP và chương trình demo
  shared/       Mô hình, đọc/ghi CSV, JSON và sinh dữ liệu
  members/      Mã nguồn theo bốn thành viên M1–M4
  benchmark/    Đo hiệu năng thuật toán
  tests/        Kiểm thử tích hợp và bộ chạy kiểm thử
  data/         Hướng dẫn; CSV sinh cục bộ, không đưa lên Git
frontend/       React, TypeScript, Tailwind CSS và biểu đồ
scripts/        Lệnh build, chạy và kiểm tra kết nối
docs/          Yêu cầu, kế hoạch thiết kế và tài liệu tham khảo
```

Mỗi thư mục thành viên có README riêng giải thích thuật toán, độ phức tạp và cách chạy. Mã Java giữ package `stockflow.*`, biên dịch ra `backend/build/classes`.

## Các lệnh thường dùng

```powershell
npm run backend:test        # Kiểm thử Java và tích hợp
npm run check:bridge        # Kiểm tra HTTP/JSON và xử lý đồng thời
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm run frontend:build
npm run backend:benchmark   # Bốn phép toán Hash, AVL và Heap
npm run benchmark:m1        # So sánh Linear / Binary / Hash
npm run demo -- m1          # Đổi m1 thành m2, m3 hoặc m4
```

Chạy riêng từng phần bằng `npm run backend:start` và `npm run frontend:dev`. Maven là tùy chọn; backend không cần thư viện JAR ngoài.

<details>
<summary><strong>Chạy backend chỉ với JDK 17, không cần npm</strong></summary>

Trong PowerShell tại thư mục gốc dự án:

```powershell
New-Item -ItemType Directory -Force backend/build/classes | Out-Null
$sourceDirs = @(
  'backend/shared', 'backend/members', 'backend/benchmark',
  'backend/app', 'backend/tests'
)
$javaFiles = Get-ChildItem $sourceDirs -Recurse -Filter *.java
javac --release 17 -encoding UTF-8 -d backend/build/classes $javaFiles.FullName
java '-Dfile.encoding=UTF-8' -cp backend/build/classes stockflow.app.StockFlowServer 8080
```

Backend tự tạo mẫu mặc định còn thiếu, giống khi chạy qua npm. Các lệnh này chỉ khởi động API; giao diện React vẫn cần Node.js.

</details>

<details>
<summary><strong>Khắc phục lỗi khởi động</strong></summary>

- **Thiếu Java hoặc javac:** cài JDK và thêm thư mục `bin` vào `PATH`.
- **Cổng 8080 đang được dùng:** dừng tiến trình cũ, hoặc đặt `$env:PORT = '8081'` trước khi chạy `npm run dev`; proxy frontend tự dùng cổng này. Có thể đặt `STOCKFLOW_API_URL` khi kết nối API ở địa chỉ riêng.
- **Thiếu gói frontend:** chạy lại `npm run setup`.
- **Vite báo Node không tương thích:** dùng bản Node LTS đáp ứng yêu cầu phía trên.
- **Giao diện vẫn hiện dữ liệu cũ:** dữ liệu làm việc được giữ khi restart. Sao lưu trước khi dùng chức năng đặt lại dữ liệu ở trang Hệ thống.

</details>

## Tài liệu đồ án

- [Yêu cầu chính thức: F01–F08 và quy định nộp bài](docs/REQUIREMENTS.md)
- [Thiết kế hệ thống và phân công](docs/PLAN.md)
- [Nguồn tham khảo, giấy phép và khai báo hỗ trợ AI](docs/REFERENCES.md)
- [Dữ liệu tiếng Việt, cách tái tạo và schema CSV](backend/data/README.md)
- [Hướng dẫn trình bày phần M1](backend/members/m1-trung-nghia/PRESENTATION.md)
