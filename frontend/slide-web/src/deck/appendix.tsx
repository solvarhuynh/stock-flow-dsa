import { Title } from "../ui/Title";
import { Table } from "./bodies";

export function Complexity() {
  return <div className="ap"><Title one a="Độ phức tạp" b="của các thao tác chính" /><div data-in="2"><Table cls="cx" head={["Thao tác", "Trung bình", "Xấu nhất", "Bộ nhớ"]} rows={[
    ["Tra mã, thêm, xóa trong bảng băm", "O(1), phép thêm tính khấu hao", "O(n)", "O(n + m)"], ["Băm lại toàn bộ bảng", "O(n + m)", "O(n + m)", "O(n + m)"], ["Chèn, xóa trong AVL", "O(log n)", "O(log n)", "O(n)"], ["Tìm khoảng giá trong AVL", "O(log n + k)", "O(log n + k)", "O(log n + k)"], ["Xem gốc Min Heap", "O(1)", "O(1)", "O(n)"], ["Thêm, sửa, xóa trong Min Heap", "O(log n)", "O(n log n) khi bảng vị trí dồn một ô", "O(n)"], ["Lấy Top K", "O(k log k)", "O(k log k)", "O(k)"], ["Thêm, lấy, xem đỉnh ngăn xếp", "O(1)", "O(1)", "O(t)"], ["Một lần sửa sản phẩm, kể cả ghi tệp", "O(n)", "O(n)", "O(n)"], ["Một lần nhập, xuất, hoàn tác, kể cả ghi tệp", "O(n + t)", "O(n log n + t)", "O(n + t)"]]} /></div>
    <p className="foot" data-in="3">n là số sản phẩm, m là số ô bảng băm, k là số kết quả, t là số giao dịch. Theo Bảng 3.3 của báo cáo.</p></div>;
}
export function Alternatives() {
  return <div className="ap"><Title one a="Vì sao không chọn" b="cấu trúc khác?" /><div data-in="2"><Table head={["Nhu cầu", "Đã chọn", "Phương án khác", "Lý do"]} rows={[
    ["Tra đúng một mã", "Bảng băm nối chuỗi", "Mảng sắp xếp, tìm nhị phân", "Tìm O(log n) và mỗi lần thêm phải dời phần tử O(n)"], ["Tìm khoảng giá", "Cây AVL", "Cây nhị phân thường", "Có thể lệch, tìm kiếm thành O(n)"], ["Lấy tồn thấp nhất", "Min Heap có bảng vị trí", "Sắp xếp lại cả kho", "Mất O(n log n) sau mỗi lần số tồn đổi"], ["Hoàn tác gần nhất", "Ngăn xếp liên kết", "Tìm ngược trong lịch sử", "Phải duyệt qua các giao dịch đã hoàn tác"]]} /></div>
    <h2 data-in="3">Phân bố khóa ảnh hưởng thế nào tới bảng băm?</h2><div data-in="3"><Table head={["1.024 mã hàng", "Số ô có dữ liệu", "Chuỗi dài nhất", "Một lần tra"]} rows={[["Phân bố đều", "1.019", "2", "0,327 µs"], ["Chung tiền tố", "1.020", "2", "0,343 µs"], ["Cố ý trùng giá trị băm", "1", "1.024", "3,076 µs"]]} /></div></div>;
}
export function Rules() {
  return <div className="ap"><Title one a="Các quy tắc nghiệp vụ" b="dễ bị hỏi" />
    <div className="duo"><section data-in="2"><h2>Top K khác với cảnh báo theo ngưỡng</h2><p>Mặt hàng tồn 4, ngưỡng 3 có thể nằm trong Top K nhưng chưa cần cảnh báo. Mặt hàng tồn 12, ngưỡng 20 phải được cảnh báo dù nhiều mặt hàng khác còn ít hơn.</p><p>Mỗi sản phẩm có ngưỡng riêng, nên cảnh báo được lập bằng cách duyệt cả kho O(n). Bộ chính có 187 mặt hàng hết và 1.072 mặt hàng chạm ngưỡng.</p></section>
      <section data-in="3"><h2>Doanh thu tính thế nào?</h2><p>Chỉ cộng các lần xuất còn hiệu lực, theo đơn giá lúc giao dịch. Đổi giá về sau không làm sai báo cáo cũ.</p><p>Bộ chính có 72 lần xuất với tổng doanh thu 219.900.000 đồng. Đây là doanh thu, không phải lợi nhuận, vì hệ thống chưa lưu giá vốn.</p></section></div>
    <h2 data-in="4">Khi nào không cho hoàn tác?</h2><div data-in="4"><Table head={["Tình huống", "Lý do từ chối"]} rows={[["Ngăn xếp rỗng", "Không còn giao dịch nào đang hiệu lực"], ["Đỉnh ngăn xếp khác giao dịch đã xác nhận", "Có giao dịch mới phát sinh sau khi mở hộp thoại"], ["Sản phẩm đã bị xóa", "Không còn sản phẩm để trả lại số tồn"], ["Hoàn tác lần nhập khi tồn nhỏ hơn số đã nhập", "Số tồn sẽ bị âm"]]} /></div></div>;
}
const TESTS: [string, string[]][] = [
  ["Dữ liệu, 1 ca", ["Cùng hạt giống sinh cùng dữ liệu, số tồn khớp lịch sử"]],
  ["M1 Bảng băm, 6 ca", ["Thêm, sửa, tìm, xóa không phân biệt hoa thường", "Hai mã trùng hẳn giá trị băm vẫn tìm đúng", "Từ chối mã đã tồn tại", "Tự băm lại, hệ số tải không quá 0,75", "100.000 sản phẩm, chuỗi dài nhất không quá 15", "Ghi và đọc lại tên tiếng Việt có dấu phẩy"]],
  ["M2 Cây AVL, 9 ca", ["Mất cân bằng LL", "Mất cân bằng RR", "Mất cân bằng LR", "Mất cân bằng RL", "Trùng giá, xóa đúng một sản phẩm", "Khoảng có kết quả và khoảng rỗng", "Đổi giá xóa đúng khóa cũ", "Chèn 5.000 rồi xóa 1.000 nút", "Phát hiện dữ liệu không hợp lệ"]],
  ["M3 Ngăn xếp, 7 ca", ["Vào sau ra trước và trạng thái rỗng", "Nhập, xuất cập nhật tồn và giá trị", "Xuất vượt tồn bị từ chối", "Hoàn tác lần xuất rồi lần nhập", "Hoàn tác khi rỗng hoặc sản phẩm đã xóa", "Doanh thu theo giá lúc bán", "Kịch bản trình diễn trước và sau hoàn tác"]],
  ["M4 Min Heap, 6 ca", ["Lấy ra theo tồn tăng dần", "Tồn bằng nhau xếp theo mã", "Cập nhật và xóa phần tử ở giữa", "Top K không đổi heap chính", "Phân biệt Top K với cảnh báo", "5.000 phần tử và 500 lần cập nhật"]],
  ["Tích hợp, 6 ca", ["Thêm, sửa, xóa và đồng bộ giá", "Nhập xuất, cảnh báo, hoàn tác, doanh thu", "Xóa sản phẩm vẫn giữ lịch sử", "Khởi động lại vẫn hoàn tác được", "Ghi tệp lỗi thì khôi phục tồn, lịch sử", "Xác nhận hoàn tác đã cũ bị từ chối"]],
];
export function Tests() {
  return <div className="ap"><Title one a="35 ca kiểm thử," b="tất cả đều đạt" /><div className="tests" data-in="2">{TESTS.map(([t, l]) => <section key={t}><h2>{t}</h2><ul>{l.map((x) => <li key={x}>{x}</li>)}</ul></section>)}</div>
    <p className="foot" data-in="3">Chạy lại bằng npm run backend:test. Theo Bảng B.1 của báo cáo, lần chạy ngày 24/12/2026.</p></div>;
}
export function Credits() {
  return <div className="ap"><Title one a="Phân công, nguồn tham khảo" b="và sử dụng AI" />
    <div data-in="2"><Table head={["Thành viên", "Phần phụ trách", "Hoàn thành"]} rows={[["Huỳnh Trung Nghĩa, 24133903", "Bảng băm; thêm, sửa, xóa sản phẩm; tra mã; tệp sản phẩm; trang sản phẩm", "100%"], ["Huỳnh Thanh Huy, 25110210", "Cây AVL; khoảng giá; kiểm tra nhất quán; đo tìm kiếm; trang đo hiệu năng", "100%"], ["Lê Quang Huy, 25110211", "Ngăn xếp; nhập, xuất, hoàn tác; tệp giao dịch; doanh thu", "100%"], ["Phùng Anh Khôi, 25110244", "Min Heap; Top K; cảnh báo; máy chủ HTTP, khóa đọc ghi; trang tổng quan", "100%"]]} /></div>
    <div className="duo"><section data-in="3"><h2>Nguồn chính</h2><ul className="src"><li>Cormen và cộng sự, Introduction to Algorithms, ấn bản 4, 2022.</li><li>Sedgewick, Wayne, Algorithms, ấn bản 4, 2011.</li><li>Adelson-Velsky, Landis, 1962 (cây AVL).</li><li>Yigit, Hash functions (hàm djb2 của D. J. Bernstein).</li><li>Frederickson, 1993 (chọn phần tử trong min-heap).</li><li>RFC 4180 (định dạng CSV) và Java SE 17 API.</li></ul></section>
      <section data-in="4"><h2>Khai báo sử dụng AI</h2><p>Antigravity/Gemini và OpenAI Codex hỗ trợ chuyển mã sang Java, tổ chức mã nguồn, giao diện, kiểm thử và tài liệu.</p><p>Claude Code hỗ trợ soạn báo cáo và dựng bộ slide này từ mã nguồn, số đo của nhóm. Cách trình bày mô hình tham khảo trang Algo Lab của Dilum Sanjaya.</p><p>Nhóm chịu trách nhiệm đọc hiểu, kiểm chứng và giải thích mã khi bảo vệ.</p></section></div></div>;
}
