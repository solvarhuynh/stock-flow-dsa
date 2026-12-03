# Nguồn tham khảo, giấy phép và liêm chính học thuật

## 1. Repository nguồn tham khảo

Dự án **StockFlow** được chuyển đổi và xây dựng lại nghiệp vụ (Đề tài 09 — Quản lý kho hàng bằng Java 17) có tham khảo kiến trúc giao diện React + TypeScript, phong cách thiết kế UI (Tailwind CSS 4, Radix UI, TanStack Router/Query, Recharts, Chế độ bảo vệ), cơ chế bridge HTTP/JSON và quy trình tổ chức module theo thành viên từ repository đồ án C++17 trước đó trong workspace (`ecommerce-warehouse-dsa` — quản lý kho & hàng đợi đơn hàng).

Các thành phần đã được tái cấu trúc hoặc viết mới hoàn toàn cho StockFlow:

- Toàn bộ backend được viết mới hoàn toàn bằng **Java 17 Core** (loại bỏ toàn bộ C++17, Trie, RecentList và Order Priority Max Heap).
- 4 cấu trúc dữ liệu lõi mới cho Đề tài 09: `ProductHashTable`, `PriceAVLTree`, `StockMinHeap` (+ `SkuIndexMap`), `TransactionStack`.
- Nghiệp vụ mới: Price Range Search, Stock In / Stock Out, Transaction History, Low-stock Alerts (phân biệt Top K và ngưỡng `reorderLevel`), Undo Transaction và Daily/Monthly Revenue Reports.

## 2. Nguồn dữ liệu & Giấy phép

**Hiện tại:** bộ mẫu mô phỏng tiếng Việt được sinh độc lập bằng `DataGenerator`; không phát hành CSV trên Git. Các trích dẫn Kaggle bên dưới mô tả bộ tiếng Anh đã dùng trước đây, không phải nguồn dữ liệu kinh doanh cho bộ mẫu mới. Xem [hướng dẫn dữ liệu](../backend/data/README.md).


- **Tập sản phẩm gốc (10.000 bản ghi SKU/tên/danh mục/tồn kho ban đầu):** Chuyển đổi từ `san_pham.csv` của repository nguồn, trích xuất từ [Global E-Commerce Dataset (1M Records, 2024–2026, v1)](https://www.kaggle.com/datasets/akrambelha/global-e-commerce-dataset-1m-records-20242026) do Akram Belhadi công bố trên Kaggle.
- **Giấy phép dữ liệu nguồn:** [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).
- **Dữ liệu giả lập bổ sung:** Giá bán theo đơn vị VND (`price`), ngưỡng cảnh báo (`reorderLevel`) và lịch sử giao dịch (`transactions.csv`) được sinh tất định bởi `stockflow.shared.DataGenerator` (seed `20260909L`) phục vụ học tập, demo và benchmark. Đây **không phải** số liệu kinh doanh thật.

## 3. Tài liệu tham khảo thuật toán

- Thomas H. Cormen, Charles E. Leiserson, Ronald L. Rivest, Clifford Stein — *Introduction to Algorithms (CLRS)*, 3rd/4th Edition (Hash Tables, Balanced Search Trees, Binary Heaps, Stacks, Merge Sort).
- Robert Sedgewick, Kevin Wayne — *Algorithms*, 4th Edition (Separate Chaining, Priority Queues, Index Priority Queues).
- Giáo trình môn *Cấu trúc dữ liệu và giải thuật (`DASA230179`)* — Khoa Công nghệ Thông tin, Trường Đại học Công nghệ Kỹ thuật TP.HCM (HCMUTE).

## 4. Thư viện & Công cụ

- **Backend:** Java 17 Standard Library (`com.sun.net.httpserver.HttpServer`, `java.nio.file`, `java.time`, `java.util.concurrent.locks`) — không phụ thuộc thư viện JAR bên ngoài.
- **Frontend:** React 19, TypeScript 5, Vite 8, TanStack Router, TanStack Query, Tailwind CSS 4, Radix UI, Lucide React, Recharts, Sonner.

## 5. Minh bạch về hỗ trợ AI

Một phần công việc chuyển đổi repository từ C++17 sang Java 17, cấu trúc hóa mã nguồn, giao diện React/TypeScript, kiểm thử và tài liệu kỹ thuật được hỗ trợ bởi công cụ AI lập trình (Antigravity / Gemini và OpenAI Codex) dưới sự chỉ đạo và kiểm duyệt yêu cầu của nhóm. Nhóm chịu trách nhiệm đọc hiểu, kiểm chứng, bảo trì và giải trình toàn bộ thuật toán trong quá trình bảo vệ đồ án.

## 6. Tham khảo thiết kế giao diện

- [Anthropic frontend-design skill](https://github.com/anthropics/skills/tree/main/skills/frontend-design): hướng dẫn chọn bố cục, màu sắc, kiểu chữ và kiểm tra giao diện; được tải về môi trường phát triển, không nhúng skill vào mã nguồn ứng dụng.
- [shadcn/ui dashboard](https://ui.shadcn.com/blocks/dashboard) và [sidebar](https://ui.shadcn.com/blocks/sidebar): tham khảo cách tổ chức điều hướng và vùng nội dung. Giao diện StockFlow được chỉnh bằng các component React/Radix hiện có.
- Phông chữ [Source Sans 3](https://github.com/adobe-fonts/source-sans) và [IBM Plex](https://github.com/IBM/plex): giấy phép SIL Open Font License; tải qua Google Fonts, có phông hệ thống dự phòng khi ngoại tuyến.
- Các nguồn dữ liệu tiếng Việt khảo sát nhưng không sử dụng: [Vietnamese E-commerce Dataset](https://github.com/phuonglt26/Vietnamese-E-commerce-Dataset), [Tiki Data Analysis](https://github.com/phamkhoa18/tiki-data-analysis).
