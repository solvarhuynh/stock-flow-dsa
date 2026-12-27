import type { ReactNode } from "react";
import { framesCanBang, framesKhoang, framesXoay } from "../algo/avl";
import { framesBam, framesRehash, framesThem, framesTim } from "../algo/hash";
import { framesLen, framesTopK, framesXuong } from "../algo/heap";
import { framesLifo, framesNut, framesUndo } from "../algo/stack";
import { framesCsv, framesDoiGia } from "../algo/system";
import { CodeSlide } from "../ui/CodeSlide";
import { Demo } from "../ui/Demo";
import { Alternatives, Complexity, Credits, Rules, Tests } from "./appendix";
import { Architecture, Closing, Cover, Problem, Results, SyncTable, TEAM } from "./bodies";

export type Group = "mo" | "cau-truc" | "thuat-toan" | "demo" | "danh-gia" | "phu-luc";
export const GROUPS: { id: Group; name: string }[] = [
  { id: "demo", name: "Demo" }, { id: "cau-truc", name: "Cấu trúc" }, { id: "thuat-toan", name: "Thuật toán" }, { id: "danh-gia", name: "Đánh giá" }, { id: "phu-luc", name: "Phụ lục" },
];
export interface SlideDef {
  id: string; group: Group; title: string; theme: "paper" | "floor" | "pine"; parts: number; secs: number;
  speaker: string; source: string; notes: string[]; qa?: [string, string][]; render: () => ReactNode;
}
// Địa chỉ mở ứng dụng thật khi máy trình bày đang chạy npm run dev.
export const LIVE_URL = "http://localhost:5173";
const [M1, M2, M3, M4] = TEAM;

/** Nguồn dữ liệu duy nhất của bộ slide: số trang, mục lục, URL và thanh tiến độ đều lấy từ đây. */
export const SLIDES: SlideDef[] = [
  { id: "1", group: "mo", title: "StockFlow", theme: "paper", parts: 1, secs: 15, speaker: M1[0], source: "Trang bìa báo cáo", render: () => <Cover />,
    notes: ["Chào thầy cô và các bạn, giới thiệu tên đề tài 09 và bốn thành viên.", "Chỉ vào kệ bên phải: bốn ngăn là bốn cấu trúc nhóm tự viết.", "Thùng màu vàng là cùng một mặt hàng, xuất hiện ở cả bốn ngăn. Sẽ theo nó suốt bài."] },
  { id: "2", group: "demo", title: "Demo: một ca làm ở kho", theme: "pine", parts: 4, secs: 60, speaker: M3[0], source: "Mục 4.1, Hình 4.1, 4.2, 4.3, A.2, A.3. Quay từ hệ thống thật, kho 10.000 sản phẩm",
    render: () => <Demo clip="kho" title={["Một ca làm", "ở kho"]} live={`${LIVE_URL}/products`} marks={[{ title: "Tra mã SF-000010", note: "Bảng băm tìm thấy sau 1 lần so sánh" }, { title: "Tìm giá 500 đến 950 nghìn", note: "Cây AVL trả 2.522 sản phẩm tăng dần" }, { title: "Nhập 15, thử xuất 30", note: "Kho chỉ có 16 nên không cho xuất" }, { title: "Xuất 6 rồi hoàn tác", note: "Tồn về 16, lịch sử vẫn còn" }]} />,
    notes: ["Mở đầu: cho xem chương trình chạy trước, phần sau mới giải thích bên trong.", "Theo chân loa Bluetooth SF-000010: tồn 1, nhập 15 thành 16, xuất 6 còn 10, hoàn tác về 16.", "Khi tới mốc 2, chỉ vào số nút đã thăm và thứ tự giá.", "Mốc 3: nút xác nhận bị khóa. Gửi thẳng yêu cầu tới máy chủ cũng nhận lỗi 409.", "Muốn làm trực tiếp: chạy npm run dev rồi bấm Mở demo trực tiếp. Mạng yếu hoặc máy lỗi thì dùng video."] },
  { id: "3", group: "demo", title: "Demo: nhìn vào bên trong", theme: "pine", parts: 4, secs: 50, speaker: M2[0], source: "Mục 4.1, Hình 4.4, A.5 đến A.9. Quay từ hệ thống thật",
    render: () => <Demo clip="lab" title={["Nhìn vào", "bên trong"]} live={`${LIVE_URL}/visualizer`} marks={[{ title: "Băm lại từ 4 lên 11 ô", note: "Thêm SF-HUB7 làm vượt ngưỡng 0,75" }, { title: "Cây AVL đang chạy", note: "Các nút có giá trong khoảng được tô màu" }, { title: "Min Heap và Top K", note: "Mười mặt hàng tồn thấp nhất" }, { title: "Đo lại ngay trên máy", note: "Chạy phép đo Top K trên Java" }]} />,
    notes: ["Phòng thực hành hiển thị trạng thái thật trong máy chủ Java, không giả lập trên trình duyệt.", "Mốc 1 cùng dữ liệu với phần Băm lại ở slide 7.", "Chưa cần giải thích thuật toán ở đây, chỉ nói mỗi cấu trúc sẽ có một slide riêng.", "Mốc 4 là một lần đo riêng nên khác số trung vị trong báo cáo."] },
  { id: "4", group: "cau-truc", title: "Cùng một kho, bốn câu hỏi khác nhau", theme: "floor", parts: 4, secs: 35, speaker: M1[0], source: "Mục 1.1, 1.2, Bảng 1.1, bộ minh họa 24 sản phẩm", render: () => <Problem />,
    notes: ["Nối từ demo: vừa thấy chương trình chạy, giờ xem vì sao cần bốn cấu trúc.", "Mỗi câu hỏi tìm theo một khóa khác nhau: mã, giá, tồn, giao dịch mới nhất.", "Nhấn mạnh: không có cấu trúc nào trả lời tốt cả bốn câu, nên cần bốn cấu trúc.", "Số tồn 4 là của bộ minh họa 24 sản phẩm. Demo vừa rồi dùng kho 10.000 sản phẩm nên tồn khác."],
    qa: [["Có dùng HashMap hay PriorityQueue không?", "Không. Bốn cấu trúc chính tự cài đặt, chỉ dùng ArrayList và thư viện cho phần phụ."]] },
  { id: "5", group: "cau-truc", title: "Một lần xuất kho đi qua ba tầng", theme: "floor", parts: 1, secs: 40, speaker: M4[0], source: "Mục 1.3, Hình 1.1, Hình 3.4, actions.java dòng 126 đến 151", render: () => <Architecture />,
    notes: ["Đi theo sáu bước đang chạy trên hình, dùng ví dụ xuất 6 loa Bluetooth.", "Khóa đọc cho nhiều người tra cứu cùng lúc, khóa ghi cho nhập xuất chạy lần lượt.", "Cây AVL không đổi khi xuất kho vì giá không đổi.", "Tầng giao diện chỉ hiển thị, mọi số liệu đều do Java trả về."],
    qa: [["Vì sao cần khóa?", "Máy chủ có 8 luồng. Không khóa thì hai lần xuất cùng lúc có thể cùng thấy đủ hàng và làm tồn âm."]] },
  { id: "6", group: "cau-truc", title: "Một sản phẩm, ba chỉ mục", theme: "floor", parts: 2, secs: 35, speaker: M1[0], source: "Mục 2.5, Hình 2.4, Bảng 2.1, actions.java dòng 63 đến 79",
    render: () => <CodeSlide title={["Một sản phẩm,", "ba chỉ mục"]} who={M1[0]} id={M1[1]} parts={[{ title: "Đổi giá", cost: "Xóa rồi chèn, O(log n)", code: "sync.gia", frames: framesDoiGia }, { title: "Thao tác nào sửa chỉ mục nào", cost: "Theo Bảng 2.1", body: <SyncTable /> }]} />,
    notes: ["Chỉ có một đối tượng trong RAM. Bảng băm, cây AVL và Min Heap cùng trỏ tới nó.", "Thứ tự bắt buộc: xóa theo giá cũ, đổi giá, chèn lại.", "Bước cuối là phản ví dụ: tìm bằng giá mới thì rẽ nhầm nhánh và nút cũ kẹt lại."],
    qa: [["Nút AVL có lưu giá riêng không?", "Có, keyPrice và keySku được chép khi tạo nút. Vì vậy phải truyền đúng giá cũ thì mới tìm thấy nút cần xóa."], ["Ghi tệp lỗi thì sao?", "Khối catch ở dòng 83 xóa khóa mới, trả giá cũ và chèn lại, nên bộ nhớ trở về như trước."]] },
  { id: "7", group: "thuat-toan", title: "Bảng băm: từ mã hàng tới đúng ô", theme: "floor", parts: 4, secs: 80, speaker: M1[0], source: "Mục 2.1, 3.1, Hình 2.1, 3.1, hash.java dòng 37 đến 47, 55 đến 67, 96 đến 112, 139 đến 155",
    render: () => <CodeSlide title={["Bảng băm:", "từ mã hàng tới đúng ô"]} who={M1[0]} id={M1[1]} parts={[{ title: "Băm mã", cost: "O(L), L là độ dài mã", code: "hash.bam", frames: framesBam }, { title: "Tìm", cost: "Trung bình O(1), xấu nhất O(n)", code: "hash.tim", frames: framesTim }, { title: "Thêm", cost: "Khấu hao O(1) trung bình", code: "hash.them", frames: framesThem }, { title: "Băm lại", cost: "O(n + m) mỗi lần", code: "hash.rehash", frames: framesRehash }]} />,
    notes: ["Trình tự cần nói: nhập mã, chuẩn hóa, băm, tìm trong ô, trả kết quả.", "Phần Tìm: SF-100Q và SF-0Q0Q trùng hẳn giá trị băm, nên bắt buộc so chuỗi bằng equals.", "Phần Thêm: kiểm tra trùng trước, rồi mới xét hệ số tải (n + 1) / m > 0,75.", "Phần Băm lại: phải giữ next trước khi đổi liên kết, nếu không sẽ mất phần sau của chuỗi."],
    qa: [["Vì sao chọn sức chứa là số nguyên tố?", "Để phép chia lấy dư phân bố đều hơn khi giá trị băm có quy luật."], ["Khi nào thành O(n)?", "Khi mọi mã rơi vào một ô. Đo với 1.024 mã cố ý trùng giá trị băm: chuỗi dài 1.024, mất 3,076 µs mỗi lần tra."], ["Vì sao ngưỡng 0,75?", "Thử trên 10.000 sản phẩm, 0,50 và 0,75 cho cùng bảng 21.911 ô, chuỗi dài nhất đều là 2. Ngưỡng 3,00 thì chuỗi dài lên 5."]] },
  { id: "8", group: "thuat-toan", title: "Cây AVL: cân bằng để tìm khoảng giá", theme: "floor", parts: 3, secs: 75, speaker: M2[0], source: "Mục 2.2, 3.2, Hình 3.2, 3.3, avl.java dòng 67 đến 86, 89 đến 111, 209 đến 223",
    render: () => <CodeSlide title={["Cây AVL:", "cân bằng để tìm khoảng giá"]} who={M2[0]} id={M2[1]} parts={[{ title: "Phép xoay", cost: "O(1) mỗi phép", code: "avl.xoay", frames: framesXoay }, { title: "Bốn trường hợp", cost: "Chèn, xóa O(log n)", code: "avl.canbang", frames: framesCanBang }, { title: "Tìm khoảng giá", cost: "O(log n + k)", code: "avl.khoang", frames: framesKhoang }]} />,
    notes: ["Vì sao cần cân bằng: thêm giá tăng dần vào cây thường thì cây lệch thành chuỗi dài n.", "Phép xoay: điểm khó là nhánh giữa phải đổi cha, thứ tự duyệt giữa không đổi.", "Bốn trường hợp: xét dấu hệ số cân bằng của nút và của con để chọn nhánh lệnh.", "Tìm khoảng: 24 sản phẩm, thăm 11 nút, lấy 7 kết quả đã xếp tăng dần."],
    qa: [["Trùng giá thì sao?", "Khóa là cặp giá và mã hàng, nên hai sản phẩm cùng giá vẫn là hai nút riêng."], ["Cây cao bao nhiêu?", "10.000 sản phẩm cao 16 tầng, 100.000 sản phẩm cao 19 tầng."], ["Xóa nút có hai con?", "Thay bằng nút nhỏ nhất của nhánh phải, rồi cân bằng lại trên đường về gốc."]] },
  { id: "9", group: "thuat-toan", title: "Ngăn xếp: hoàn tác giao dịch mới nhất", theme: "floor", parts: 3, secs: 60, speaker: M3[0], source: "Mục 2.4, 3.4, Hình 2.3, Bảng 3.2, stack.java dòng 10 đến 18 và 23 đến 41, transactions.java",
    render: () => <CodeSlide title={["Ngăn xếp:", "hoàn tác giao dịch mới nhất"]} who={M3[0]} id={M3[1]} parts={[{ title: "Nút liên kết", cost: "push O(1)", code: "stack.nut", frames: framesNut }, { title: "Vào sau, ra trước", cost: "push, pop, peek O(1)", code: "stack.lifo", frames: framesLifo }, { title: "Hoàn tác", cost: "O(1) ở ngăn xếp, O(log n) ở heap", code: "stack.undo", frames: framesUndo }]} />,
    notes: ["Nút có hai trường final: data và next. top luôn trỏ tới nút mới nhất.", "Kịch bản: 20, nhập 15 thành 35, xuất 6 còn 29, xuất 30 bị chặn, hoàn tác về 35.", "Phân biệt: lịch sử giữ mọi giao dịch, ngăn xếp chỉ giữ giao dịch còn hiệu lực.", "Kiểm tra xong mọi điều kiện rồi mới pop."],
    qa: [["Tắt máy rồi mở lại có hoàn tác được không?", "Được. loadHistory đọc tệp giao dịch và chỉ đẩy lại các dòng ACTIVE vào ngăn xếp."], ["Cả thao tác hoàn tác có phải O(1) không?", "Không. Ngăn xếp O(1), sửa heap O(log n), ghi lại hai tệp O(n + t)."]] },
  { id: "10", group: "thuat-toan", title: "Min Heap: tồn thấp nhất ở gốc", theme: "floor", parts: 3, secs: 70, speaker: M4[0], source: "Mục 2.3, 3.3, Hình 2.2, Bảng 3.1, heap.java dòng 133 đến 142 và 145 đến 162, alerts.java dòng 20 đến 50",
    render: () => <CodeSlide title={["Min Heap:", "tồn thấp nhất ở gốc"]} who={M4[0]} id={M4[1]} parts={[{ title: "Vun lên", cost: "O(log n)", code: "heap.len", frames: framesLen }, { title: "Vun xuống", cost: "O(log n)", code: "heap.xuong", frames: framesXuong }, { title: "Top K", cost: "O(k log k)", code: "heap.topk", frames: framesTopK }]} />,
    notes: ["Cây chỉ là cách nhìn, dữ liệu thật nằm trong mảng bên dưới. SF-14 là viết tắt của SF-000014.", "Heap không phải mảng đã sắp xếp, chỉ bảo đảm cha không lớn hơn con.", "Tồn giảm thì vun lên, tồn tăng thì vun xuống.", "Top K dùng heap phụ chứa chỉ số, heap chính giữ nguyên."],
    qa: [["Làm sao biết sản phẩm đang ở ô nào?", "heap_index là bảng băm phụ ghi vị trí của từng mã, cập nhật trong hàm swap."], ["Xây heap mất bao lâu?", "Xây từ dưới lên là O(n). Chương trình thêm lần lượt từng sản phẩm khi nạp dữ liệu nên xấu nhất là O(n log n)."], ["Vì sao heap phụ tối đa 2k + 1?", "Bắt đầu với 1 phần tử, mỗi bước thêm nhiều nhất 2, làm k bước."]] },
  { id: "11", group: "danh-gia", title: "Số đo có khớp với Big-O không?", theme: "paper", parts: 3, secs: 45, speaker: M2[0], source: "Mục 4.3, 4.4, Bảng 4.2 đến 4.5, Hình 4.5, 4.6", render: () => <Results />,
    notes: ["Cùng dữ liệu, cùng điều kiện, trung vị của năm lần chạy độc lập.", "Tra mã: tuyến tính tăng theo n, bảng băm gần như nằm ngang.", "Khoảng giá: lợi thế giảm còn 6 lần vì khoảng đo chứa một phần tư kho, k rất lớn.", "Số đo cùng xu hướng với lý thuyết nhưng không thay cho chứng minh Big-O."],
    qa: [["Vì sao n = 100 lại chậm hơn n = 1.000?", "Máy ảo Java còn đang biên dịch mã nóng ở những lần đo đầu."], ["Chưa đo gì?", "Chưa đo riêng ngăn xếp, thời gian phản hồi HTTP và thời gian ghi tệp ở nhiều quy mô."]] },
  { id: "12", group: "danh-gia", title: "Kết luận và hỏi đáp", theme: "pine", parts: 1, secs: 15, speaker: M1[0], source: "Mục 5.2, 5.3", render: () => <Closing />,
    notes: ["Nhắc lại: mỗi cấu trúc phục vụ một câu hỏi, cả ba chỉ mục dùng chung một đối tượng.", "Nói thẳng ba hạn chế và hướng xử lý.", "Khi thầy cô hỏi, bấm O để mở tổng quan hoặc bấm Phụ lục."] },
  { id: "p1", group: "phu-luc", title: "Độ phức tạp của các thao tác chính", theme: "paper", parts: 1, secs: 0, speaker: "Cả nhóm", source: "Bảng 3.3", render: () => <Complexity />, notes: ["Tách chi phí của riêng cấu trúc với chi phí cả nghiệp vụ có ghi tệp."] },
  { id: "p2", group: "phu-luc", title: "Vì sao không chọn cấu trúc khác?", theme: "paper", parts: 1, secs: 0, speaker: "Cả nhóm", source: "Bảng 2.2, Bảng 4.6", render: () => <Alternatives />, notes: ["Dùng khi được hỏi lý do chọn cấu trúc hoặc trường hợp xấu nhất của bảng băm."] },
  { id: "p3", group: "phu-luc", title: "Ghi an toàn hai tệp CSV", theme: "floor", parts: 1, secs: 0, speaker: `${M1[0]}, ${M3[0]}`, source: "Mục 3.5, Hình 3.5, inventory_csv.java dòng 81 đến 99",
    render: () => <CodeSlide title={["Ghi an toàn", "hai tệp CSV"]} parts={[{ title: "Ghi hai tệp", cost: "Chuẩn bị xong cả hai bản mới rồi mới thay, O(n + t)", code: "csv.hai", frames: framesCsv }]} />, notes: ["Lỗi khi chuẩn bị: tệp đang dùng chưa bị đụng tới.", "Lỗi khi thay tệp thứ hai: khôi phục tệp sản phẩm từ bản sao.", "Chưa bảo đảm khi mất điện đúng giữa hai lần thay."] },
  { id: "p4", group: "phu-luc", title: "Các quy tắc nghiệp vụ dễ bị hỏi", theme: "paper", parts: 1, secs: 0, speaker: "Cả nhóm", source: "Mục 3.3, 3.4, Bảng 3.2, Hình A.5", render: () => <Rules />, notes: ["Phân biệt Top K với cảnh báo theo ngưỡng.", "Doanh thu dùng đơn giá đã lưu trong giao dịch."] },
  { id: "p5", group: "phu-luc", title: "35 ca kiểm thử", theme: "paper", parts: 1, secs: 0, speaker: "Cả nhóm", source: "Bảng 4.1, Bảng B.1", render: () => <Tests />, notes: ["Mỗi người nói được ít nhất hai ca của phần mình."] },
  { id: "p6", group: "phu-luc", title: "Phân công, nguồn tham khảo và sử dụng AI", theme: "paper", parts: 1, secs: 0, speaker: "Cả nhóm", source: "Bảng 5.1, Tài liệu tham khảo", render: () => <Credits />, notes: ["Trả lời thẳng phần nào có AI hỗ trợ và phần nào nhóm tự kiểm chứng."] },
];
export const MAIN = SLIDES.filter((s) => s.group !== "phu-luc").length;
export const pageLabel = (i: number) => (i < MAIN ? `${String(i + 1).padStart(2, "0")} / ${MAIN}` : `P${i - MAIN + 1} / P${SLIDES.length - MAIN}`);
