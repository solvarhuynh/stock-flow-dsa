# Nguồn tham khảo và khai báo AI

## 1. Nguồn mã và thuật toán

StockFlow được phát triển bởi Java 17 cho bài toán kho hàng.

- Cormen, Leiserson, Rivest, Stein — *Introduction to Algorithms*, bản 3/4: Hash Table, cây cân bằng, Heap, Stack và Merge Sort.
- Sedgewick, Wayne — *Algorithms*, bản 4: Separate Chaining, Priority Queue và Index Priority Queue.
- Giáo trình *Cấu trúc dữ liệu và giải thuật (DASA230179)* — Khoa CNTT, HCMUTE.

## 2. Nguồn dữ liệu và giấy phép

- **Bộ hiện tại:** mẫu mô phỏng tiếng Việt sinh độc lập bằng [data.java](../backend/shared/data.java), không phải số liệu kinh doanh thật. Cách tạo và định dạng xem [README dữ liệu](../data/README.md).
- **Bộ tiếng Anh trước đây:** 10.000 sản phẩm chuyển từ `san_pham.csv` của repository tham khảo; nguồn [Global E-Commerce Dataset — Akram Belhadi](https://www.kaggle.com/datasets/akrambelha/global-e-commerce-dataset-1m-records-20242026), giấy phép [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0). Bộ này không được dùng làm nguồn cho mẫu tiếng Việt hiện tại.
- **Đã khảo sát, không sử dụng:** [Vietnamese E-commerce Dataset](https://github.com/phuonglt26/Vietnamese-E-commerce-Dataset) và [Tiki Data Analysis](https://github.com/phamkhoa18/tiki-data-analysis).

## 3. Nguồn thiết kế giao diện

- [Anthropic frontend-design skill](https://github.com/anthropics/skills/tree/main/skills/frontend-design): tham khảo bố cục, màu sắc và kiểu chữ.
- shadcn/ui: tham khảo bố cục [dashboard](https://ui.shadcn.com/blocks/dashboard) và [sidebar](https://ui.shadcn.com/blocks/sidebar).
- [Interface Design](https://github.com/Dammyjay93/interface-design): hướng dẫn phân cấp và mật độ giao diện; tham khảo nhóm điều hướng của [Shopify Admin](https://help.shopify.com/en/manual/shopify-admin/shopify-admin-overview) và nội dung tổng quan kho của [Zoho Inventory](https://www.zoho.com/us/inventory/help/getting-started/dashboard.html).
- Phông [Source Sans 3](https://github.com/adobe-fonts/source-sans) và [IBM Plex](https://github.com/IBM/plex): giấy phép SIL Open Font License, tải qua Google Fonts.

## 4. Công cụ AI

Antigravity/Gemini và OpenAI Codex hỗ trợ chuyển đổi Java, tổ chức mã nguồn, giao diện, kiểm thử và tài liệu. Nhóm chịu trách nhiệm đọc hiểu, kiểm chứng và giải thích mã nguồn khi bảo vệ.
