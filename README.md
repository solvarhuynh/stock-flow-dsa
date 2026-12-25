<div align="center">
  <img src="docs/assets/banner.svg" alt="StockFlow — Quản lý kho hàng" width="70%">
  <h1>Đề 09: Hệ thống quản lý kho hàng</h1>
  <p><strong>Nhóm 10</strong> · Cấu trúc dữ liệu và giải thuật · HCMUTE  |  GVHD: Lê Quang Thái</p>
  <p>
    <img src="https://img.shields.io/badge/Java-17-ED8B00?style=flat&logo=openjdk&logoColor=white" alt="Java 17" height="20">
    <img src="https://img.shields.io/badge/React-19-61DAFB?style=flat&logo=react&logoColor=white" alt="React 19" height="20">
    <img src="https://img.shields.io/badge/TypeScript-5-3178C6?style=flat&logo=typescript&logoColor=white" alt="TypeScript 5" height="20">
    <img src="https://img.shields.io/badge/Node.js-22-339933?style=flat&logo=nodedotjs&logoColor=white" alt="Node.js 22" height="20">
    <img src="https://img.shields.io/badge/Tailwind-4-06B6D4?style=flat&logo=tailwindcss&logoColor=white" alt="Tailwind CSS 4" height="20">
  </p>
</div>

StockFlow là ứng dụng quản lý kho hàng, dùng **bảng băm, cây AVL, Min Heap và ngăn xếp tự cài đặt**.

## Báo cáo và slide

- Báo cáo Word: [report/NHOM10-BAO CAO CUOI KY.docx](report/NHOM10-BAO%20CAO%20CUOI%20KY.docx)
- Slide trình bày (web, thay cho PowerPoint): <https://stockflow-nhom10.vercel.app>. Mã nguồn ở [frontend/slide-web](frontend/slide-web/).

## Giao diện

![Giao diện tổng quan StockFlow với dữ liệu mô phỏng tiếng Việt](docs/assets/interface-preview.png)

## Quy trình hoạt động

![Sơ đồ quy trình hoạt động của StockFlow](docs/assets/pipeline.svg)

## Chạy nhanh

Cài **JDK 17 trở lên** và **Node.js 22.13+ thuộc dòng 22, hoặc bản LTS mới hơn tương thích Vite 8**. Kiểm tra `java -version`, `javac -version` và `node -v` trước khi chạy.

```powershell
git clone https://github.com/solvarhuynh/stock-flow-dsa.git
cd stock-flow-dsa
npm run setup
npm run dev
```

Mở **http://localhost:5173**. Backend chạy tại `127.0.0.1:8080`; kiểm tra bằng `http://127.0.0.1:8080/api/health`. Nhấn `Ctrl+C` trong terminal để dừng.

Lần chạy đầu, Java tự tạo bộ mẫu mô phỏng tiếng Việt nếu chưa có CSV, rồi sao chép sang dữ liệu làm việc. **Trong `data/`, Git chỉ theo dõi README**; không cần tải tập dữ liệu bên ngoài. Dữ liệu làm việc được giữ sau khi khởi động lại. Xem [hướng dẫn dữ liệu](data/README.md) trước khi tạo lại mẫu hoặc đặt lại kho.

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

**Nhóm 10**, đề tài 09: Hệ thống quản lý kho hàng.

| MSSV | Họ và tên | Phạm vi phụ trách |
| --- | --- | --- |
| 24133903 | Huỳnh Trung Nghĩa | [M1: Sản phẩm, bảng băm, tra SKU và giao diện](backend/members/m1-trung-nghia/) |
| 25110210 | Huỳnh Thanh Huy | [M2: AVL, khoảng giá, kiểm tra chỉ mục và đo tìm kiếm](backend/members/m2-thanh-huy/) |
| 25110211 | Lê Quang Huy | [M3: Giao dịch, Stack và doanh thu](backend/members/m3-quang-huy/) |
| 25110244 | Phùng Anh Khôi | [M4: Min Heap, cảnh báo, HTTP và tổng quan](backend/members/m4-anh-khoi/) |

Đây là trách nhiệm học, bảo trì và bảo vệ được phân lại, không phải xác nhận tác giả lịch sử. Tích hợp được chia theo nghiệp vụ trong [kế hoạch](docs/PLAN.md#5-phân-công-4-thành-viên); các thay đổi có hỗ trợ AI được khai báo trong [tài liệu tham khảo](docs/REFERENCES.md).

## Cấu trúc dự án

```text
stockflow-dsa/
├── README.md                    Hướng dẫn dự án
├── package.json                 Lệnh chạy và kiểm tra
├── backend/
│   ├── app/                     Máy chủ, điều phối và demo
│   ├── shared/                  Mô hình, CSV, JSON và sinh dữ liệu
│   ├── members/
│   │   ├── m1-trung-nghia/      Sản phẩm và Hash Table
│   │   ├── m2-thanh-huy/        AVL và tìm kiếm
│   │   ├── m3-quang-huy/        Giao dịch, Stack và doanh thu
│   │   └── m4-anh-khoi/         Min Heap và cảnh báo
│   ├── benchmark/               Đo hiệu năng
│   └── tests/                   Kiểm thử
├── data/                        README; CSV sinh cục bộ
│   ├── sample/                  Dữ liệu mẫu
│   └── local/                   Dữ liệu làm việc
├── frontend/                    React, TypeScript và giao diện
├── scripts/                     Build, chạy và kiểm tra kết nối
└── docs/                        Yêu cầu, kế hoạch và tài liệu tham khảo
```

Mỗi thư mục thành viên có README riêng giải thích thuật toán, độ phức tạp và cách chạy. Mã Java giữ package `stockflow.*`, biên dịch ra `backend/build/classes`.

Tên file Java viết thường, ngắn theo chức năng: `demo.java`, `hash.java`, `avl.java`, `stack.java`, `heap.java`. Ưu tiên ít file theo chức năng; file thuật toán có thể khoảng 200–350 dòng. Mỗi module có 4 file Java, gồm file thuật toán, file hỗ trợ truy vấn/trực quan hóa và `demo.java`; kiểm thử nằm riêng ở `backend/tests/m1_test.java` đến `m4_test.java`, đo hiệu năng ở `backend/benchmark/`. Khi học để báo cáo, đọc `demo.java` → file thuật toán của thành viên → `mX_test.java`; README từng thành viên chỉ rõ các file hỗ trợ truy vấn, trực quan hóa và đo hiệu năng. Bốn file cùng tên `demo.java` thuộc bốn package khác nhau nên chạy riêng qua `npm run demo -- m1` đến `m4`.

## Các lệnh thường dùng

```powershell
npm run backend:test        # Kiểm thử Java và tích hợp
npm run check:bridge        # Kiểm tra HTTP/JSON và xử lý đồng thời
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm run frontend:build
npm run backend:benchmark   # Bốn phép toán Hash, AVL và Heap
npm run benchmark:m2        # M2: so sánh Linear / Binary / Hash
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
java '-Dfile.encoding=UTF-8' -cp backend/build/classes stockflow.app.server 8080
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
