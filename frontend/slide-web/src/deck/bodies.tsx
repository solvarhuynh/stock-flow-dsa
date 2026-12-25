import { useMemo } from "react";
import type { Frame, Item, Tone } from "../algo/types";
import { framesKienTruc } from "../algo/system";
import { useKeys, useSlide } from "../ui/context";
import { usePlayer, useReducedMotion } from "../ui/hooks";
import { LogChart } from "../ui/LogChart";
import { Stage } from "../ui/Stage";
import { Steps } from "../ui/Steps";

export const TEAM = [["Huỳnh Trung Nghĩa", "24133903"], ["Huỳnh Thanh Huy", "25110210"], ["Lê Quang Huy", "25110211"], ["Phùng Anh Khôi", "25110244"]] as const;

/** Kệ hàng bốn ngăn, mỗi ngăn một cấu trúc. Thùng vàng là cùng một mặt hàng SF-000010. */
function rackFrame(): Frame {
  const it: Item[] = []; let n = 0;
  const box = (id: string, x: number, y: number, w: number, h: number, label: string, tone: Tone = "plain", size = 24): Item => ({ k: "box", id, x, y, w, h, d: 18, label, size, tone, from: [x, y - 190], delay: 120 + n++ * 48, z: 4 });
  for (const [i, x] of [40, 492, 944].entries()) it.push({ k: "slab", id: `up${i}`, x, y: 60, w: 16, h: 800, d: 54, tone: "plain", z: 0 });
  it.push({ k: "slab", id: "bm1", x: 40, y: 410, w: 920, h: 50, d: 54, tone: "plain", z: 1 }, { k: "slab", id: "bm2", x: 40, y: 828, w: 920, h: 50, d: 54, tone: "plain", z: 1 });
  const tag = (id: string, x: number, y: number, text: string): Item => ({ k: "text", id, x, y, text, size: 27, weight: 700, tone: "ink", anchor: "start", z: 3 });
  it.push(tag("t1", 78, 445, "Bảng băm: mã hàng"), tag("t2", 530, 445, "Cây AVL: giá bán"), tag("t3", 78, 863, "Ngăn xếp: giao dịch"), tag("t4", 530, 863, "Min Heap: số tồn"));
  [0, 1, 2, 3].forEach((i) => it.push({ k: "slab", id: `hs${i}`, x: 92, y: 146 + i * 72, w: 356, h: 7, d: 20, tone: "plain", z: 2 }, { k: "text", id: `hn${i}`, x: 67, y: 150 + i * 72, text: String(i), size: 24, weight: 700, tone: "ink", z: 3 }));
  it.push(box("h1", 196, 119, 74, 42, "…04"), box("h2", 196, 191, 74, 42, "…10", "active"), box("h3", 300, 191, 74, 42, "…21"), box("h4", 196, 335, 74, 42, "…07"), { k: "edge", id: "he", a: "h2", b: "h3", kind: "next", z: 3 });
  const tree = (p: string, nodes: [string, number, number, Tone?][], par: number[]) => { nodes.forEach(([l, x, y, t], i) => it.push(box(p + i, x, y, 84, 48, l, t, 25))); par.forEach((a, i) => { if (a >= 0) it.push({ k: "edge", id: `${p}e${i}`, a: p + a, b: p + i, kind: "tree", z: 3 }); }); };
  tree("a", [["460", 716, 122], ["285", 612, 228], ["900", 824, 228], ["245", 562, 340], ["405", 662, 340], ["560", 766, 340], ["920", 876, 340, "active"]], [-1, 0, 0, 1, 1, 2, 2]);
  [["Nhập 5", "plain"], ["Xuất 2", "plain"], ["Nhập 15", "plain"], ["Xuất 6", "active"]].forEach(([l, t], i) => it.push(box(`s${i}`, 262, 794 - i * 76, 210, 58, l, t as Tone, 28)));
  tree("m", [["0", 716, 540], ["4", 612, 646, "active"], ["6", 824, 646], ["6", 562, 758], ["6", 662, 758], ["10", 766, 758], ["117", 876, 758]], [-1, 0, 0, 1, 1, 2, 2]);
  return { items: it, lines: [], say: "" };
}
export function Rack() { const f = useMemo(rackFrame, []); return <Stage frame={f} w={1030} h={900} label="Kệ hàng bốn ngăn: bảng băm, cây AVL, ngăn xếp và Min Heap. Cùng một mặt hàng được tô vàng ở cả bốn ngăn." />; }

export function Cover() {
  return (
    <div className="cover">
      <div className="cover-l">
        <p className="cover-k" data-in="1">Đề tài 09, Cấu trúc dữ liệu và giải thuật</p>
        <h1><span className="mask"><span>Stock</span></span><span className="mask"><span>Flow</span></span></h1>
        <p className="cover-d" data-in="3">Hệ thống quản lý kho hàng với bốn cấu trúc dữ liệu tự cài đặt bằng Java</p>
        <dl className="team" data-in="4">{TEAM.map(([a, b]) => <div key={b}><dt>{a}</dt><dd>{b}</dd></div>)}</dl>
        <p className="cover-gv" data-in="5">Nhóm 10. Giảng viên hướng dẫn: <b>Lê Quang Thái</b></p>
      </div>
      <div className="cover-r"><Rack /></div>
    </div>
  );
}

const ASK = [
  { q: "Loa này còn bao nhiêu chiếc?", key: "Mã hàng", ds: "Bảng băm", cost: "O(1) trung bình", f: 0 },
  { q: "Mặt hàng nào giá từ 500 đến 950 nghìn?", key: "Giá bán", ds: "Cây AVL", cost: "O(log n + k)", f: 1 },
  { q: "Mặt hàng nào tồn ít nhất?", key: "Số tồn", ds: "Min Heap", cost: "O(k log k) cho Top K", f: 2 },
  { q: "Vừa xuất nhầm, trả lại được không?", key: "Giao dịch mới nhất", ds: "Ngăn xếp", cost: "O(1) tại đỉnh", f: 3 },
];
export function Problem() {
  const { part, setPart } = useSlide();
  const rows = [["Mã hàng", "SF-000010"], ["Giá bán", "920.000 đ"], ["Số tồn", "4 chiếc"], ["Giao dịch mới nhất", "Xuất 6"]];
  return (
    <div className="pb">
      <h1 data-in="1">Cùng một kho, bốn câu hỏi khác nhau</h1>
      <div className="crate" data-in="2">
        <p className="crate-n">Loa Bluetooth</p>
        <dl>{rows.map(([a, b], i) => <div key={a} data-on={ASK[part].f === i}><dt>{a}</dt><dd>{b}</dd></div>)}</dl>
        <div className="bars" aria-hidden="true" />
      </div>
      <ol className="asks">
        {ASK.map((a, i) => <li key={a.q} data-in={String(i + 2)}><button onClick={() => setPart(i)} aria-current={i === part ? "step" : undefined}><i>{i + 1}</i><b>{a.q}</b><span>Tìm theo {a.key.toLowerCase()}</span><strong>{a.ds}</strong><em>{a.cost}</em></button></li>)}
      </ol>
      <p className="pb-foot" data-in="6">Nếu chỉ dùng một mảng, câu nào cũng phải duyệt lại cả kho 10.000 sản phẩm. Hệ thống đã chạy đủ 6 chức năng bắt buộc và 2 chức năng nâng cao.</p>
    </div>
  );
}

const FLOW = ["Giao diện gửi yêu cầu", "Lấy khóa ghi", "Bảng băm tìm sản phẩm", "Kiểm tra và ghi giao dịch", "Min Heap sửa vị trí", "Ghi CSV, trả kết quả"];
export function Architecture() {
  const { read } = useSlide(); const still = useReducedMotion(); const frames = useMemo(framesKienTruc, []);
  const pl = usePlayer(frames.map((f) => f.dur ?? 2400), !still && !read);
  useKeys({ up: () => pl.go(pl.step - 1), down: () => pl.go(pl.step + 1), play: pl.toggle, replay: pl.replay });
  return (
    <div className="ar">
      <h1 data-in="1">Một lần xuất kho đi qua ba tầng</h1>
      <div className="ar-map" data-noswipe={read || undefined}><Stage frame={frames[pl.step]} w={1190} h={690} label={`Kiến trúc ba tầng. ${frames[pl.step].say}`} /></div>
      <div className="ar-side" data-in="3">
        <ol>{FLOW.map((t, i) => <li key={t}><button onClick={() => pl.go(i)} aria-current={i === pl.step ? "step" : undefined} data-done={i < pl.step || undefined}><i>{i + 1}</i>{t}</button></li>)}</ol>
        <Steps frames={frames} player={pl} read={false} />
      </div>
    </div>
  );
}

const OPS = [["Thêm sản phẩm", "Thêm mã", "Chèn khóa", "Thêm nút", "Không đổi"], ["Đổi giá", "Không đổi", "Xóa khóa cũ, chèn khóa mới", "Không đổi", "Không đổi"], ["Nhập, xuất hàng", "Không đổi", "Không đổi", "Sửa vị trí", "Đẩy giao dịch"], ["Hoàn tác", "Không đổi", "Không đổi", "Sửa vị trí", "Lấy khỏi đỉnh"], ["Xóa sản phẩm", "Xóa mã", "Xóa khóa", "Xóa nút", "Giữ nguyên"]];
export function SyncTable() {
  return (
    <div className="syn">
      <Table head={["Thao tác", "Bảng băm", "Cây AVL", "Min Heap", "Ngăn xếp"]} rows={OPS} mute={["Không đổi", "Giữ nguyên"]} />
      <p>Chỉ mục nào có khóa thay đổi thì mới phải cập nhật. Xóa sản phẩm không xóa lịch sử, nên hoàn tác giao dịch của sản phẩm đã xóa sẽ bị từ chối.</p>
    </div>
  );
}
export function Table({ head, rows, mute = [], cls = "" }: { head: string[]; rows: React.ReactNode[][]; mute?: string[]; cls?: string }) {
  return <div className="tw" tabIndex={0} data-noswipe><table className={`data ${cls}`}><thead><tr>{head.map((h) => <th key={h} scope="col">{h}</th>)}</tr></thead><tbody>{rows.map((r, i) => <tr key={i}>{r.map((c, j) => j === 0 ? <th key={j} scope="row">{c}</th> : <td key={j} data-mute={mute.includes(String(c)) || undefined}>{c}</td>)}</tr>)}</tbody></table></div>;
}

const XS = [100, 1000, 10000, 100000]; const G = "#0C8A62", O = "#C2620A", B = "#4F63B8";
const RES = [
  { tab: "Tra một mã", big: "0,565 µs", vs: "Bảng băm với 100.000 sản phẩm. Tìm tuyến tính mất 554,498 µs.", cap: "Tìm một mã có trong kho (Bảng 4.3)", lo: -1, hi: 3,
    s: [{ name: "Tuyến tính", color: O, vals: [4.763, 14.66, 54.635, 554.498] }, { name: "Nhị phân", color: B, vals: [3.938, 2.788, 1.048, 1.923] }, { name: "Bảng băm", color: G, vals: [1.395, 0.295, 0.395, 0.565], own: true }],
    more: ["Dựng bảng băm mất 39,90 ms, bù lại sau khoảng 72 lần tra.", "Nhị phân cũng rất nhanh, nhưng mỗi lần thêm phải dời phần tử O(n).", "Ở n = 100 số đo còn chịu ảnh hưởng lúc máy ảo Java biên dịch."] },
  { tab: "Khoảng giá", big: "6,0 lần", vs: "Cây AVL nhanh hơn lọc rồi sắp xếp ở 100.000 sản phẩm.", cap: "Tìm giá từ 500.000 đến 950.000 đồng (Bảng 4.4)", lo: 0, hi: 5,
    s: [{ name: "Lọc, sắp xếp", color: O, vals: [50.357, 277.67, 2229.907, 12433.843] }, { name: "Cây AVL", color: G, vals: [5.977, 10.603, 105.33, 2055.43], own: true }],
    more: ["Khoảng này chứa khoảng một phần tư kho nên k lớn, phần lớn thời gian là đọc kết quả.", "n = 100.000: thăm 25.330 nút để lấy 25.315 kết quả, chỉ dư 15 nút.", "Cây cao 19 tầng, trong khi cây lệch hoàn toàn sẽ cao 100.000 tầng."] },
  { tab: "Top 10 tồn thấp", big: "18,77 µs", vs: "Heap phụ với 100.000 sản phẩm. Sắp xếp cả kho mất 66.925,40 µs.", cap: "Lấy 10 sản phẩm tồn thấp nhất (Bảng 4.4)", lo: 1, hi: 5,
    s: [{ name: "Sắp xếp", color: O, vals: [109.54, 1100.91, 6157.36, 66925.4] }, { name: "Heap phụ", color: G, vals: [16.47, 11.26, 13.38, 18.77], own: true }],
    more: ["n tăng 1.000 lần, thời gian vẫn nằm trong khoảng 11 đến 19 µs.", "Đúng với phân tích O(k log k): k cố định bằng 10 nên không phụ thuộc n."] },
];
export function Results() {
  const { part, setPart } = useSlide(); const r = RES[part];
  return (
    <div className="rs">
      <h1 data-in="1">Số đo có khớp với Big-O không?</h1>
      <div className="tabs" role="tablist" data-in="2">{RES.map((x, i) => <button key={x.tab} role="tab" aria-selected={i === part} onClick={() => setPart(i)}><i>{i + 1}</i>{x.tab}</button>)}</div>
      <div className="rs-l" key={part} data-in="2"><p className="big">{r.big}</p><p className="vs">{r.vs}</p><ul>{r.more.map((m) => <li key={m}>{m}</li>)}</ul></div>
      <div className="rs-r" key={`c${part}`} data-in="3"><LogChart xs={XS} series={r.s} lo={r.lo} hi={r.hi} caption={r.cap} /></div>
      <p className="env" data-in="4">Trung vị của 5 lần chạy độc lập, trên AMD Ryzen 7 7840HS, Windows 11, JDK 27.0.1. Chỉ đo phần thuật toán, không gồm HTTP, JSON và ghi tệp.</p>
    </div>
  );
}

export function Closing() {
  return (
    <div className="end">
      <h1><span className="mask"><span>Cảm ơn đã</span></span><span className="mask"><span>lắng nghe</span></span></h1>
      <div className="end-c">
        <section data-in="3"><h2>Đã làm được</h2><ul><li>Đủ 8 chức năng trên kho 10.000 sản phẩm.</li><li>Bốn cấu trúc tự viết, 35 trên 35 ca kiểm thử đạt.</li><li>Kiểm tra nhất quán không thấy sai lệch giữa ba chỉ mục sau khi sửa giá, nhập, xuất, hoàn tác và khởi động lại.</li></ul></section>
        <section data-in="4"><h2>Còn hạn chế</h2><ul><li>Mỗi lần nhập xuất ghi lại cả hai tệp. Hướng xử lý: ghi thêm nhật ký vào cuối tệp.</li><li>Chưa chịu được mất điện giữa hai lần thay tệp. Hướng xử lý: phục hồi từ nhật ký.</li><li>djb2 không chống được mã cố ý trùng giá trị băm. Hướng xử lý: thêm bước xáo trộn ngẫu nhiên.</li></ul></section>
      </div>
      <p className="end-q" data-in="5">Mời thầy cô và các bạn đặt câu hỏi. Phụ lục có bảng độ phức tạp, ca kiểm thử và nguồn tham khảo.</p>
      <div className="end-r"><Rack /></div>
    </div>
  );
}
