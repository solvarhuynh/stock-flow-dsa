import type { Frame, Item, Tone } from "./types";

type Tx = { id: string; text: string };
const T1: Tx = { id: "TXN-1", text: "NHẬP 15" };
const T2: Tx = { id: "TXN-2", text: "XUẤT 6" };
const T3: Tx = { id: "TXN-3", text: "XUẤT 2" };

interface PileOpt { x: number; w: number; base: number; h: number; tone?: Record<string, Tone>; floating?: Tx; next?: boolean; topAt?: string | null }
/** Chồng thùng trên pallet. st[0] là đáy, phần tử cuối là đỉnh. */
function pile(st: Tx[], o: PileOpt): Item[] {
  const items: Item[] = [{ k: "slab", id: "pallet", x: o.x - o.w / 2 - 26, y: o.base, w: o.w + 52, h: 16, d: 38, tone: "plain", z: 0 }];
  const y = (i: number) => o.base - 6 - o.h / 2 - i * (o.h + (o.next ? 46 : 14));
  st.forEach((t, i) => {
    items.push({ k: "box", id: t.id, x: o.x, y: y(i), w: o.w, h: o.h, d: 26, label: t.text, sub: t.id, size: 30, tone: o.tone?.[t.id] ?? "plain", z: 2 + i, from: [o.x, y(i) - 150] });
    if (o.next && i > 0) items.push({ k: "edge", id: `nx${t.id}`, a: t.id, b: st[i - 1].id, kind: "down", tone: "active", z: 9 });
  });
  const ti = o.topAt === null ? -1 : o.topAt ? st.findIndex((t) => t.id === o.topAt) : st.length - 1;
  const ty = ti >= 0 ? y(ti) : o.base - 34;
  items.push({ k: "pill", id: "top", x: o.x - o.w / 2 - 130, y: ty, text: ti >= 0 ? "top" : "top = null", tone: "tape", size: 26, point: [o.x - o.w / 2 - 6, ty], z: 10 });
  return items;
}

/** 1. Nút liên kết và phép push. */
export function framesNut(): Frame[] {
  const o = { x: 520, w: 270, base: 500, h: 80, next: true } as const;
  const nul: Item = { k: "text", id: "nul", x: 720, y: 508, text: "next = null", size: 22, tone: "sub", anchor: "start" };
  const size = (n: number): Item => ({ k: "text", id: "sz", x: 940, y: 44, text: `size = ${n}`, size: 28, weight: 700, tone: "ink", anchor: "end" });
  return [
    { lines: [20, 21], dur: 2200, say: "Ngăn xếp chỉ giữ hai biến: top trỏ tới nút trên cùng và size. Lúc đầu top bằng null.", items: [...pile([], o), size(0)] },
    { lines: [10, 11, 12, 14, 15, 16], dur: 2800, say: "Mỗi nút giữ một giao dịch và tham chiếu next tới nút bên dưới. Nút đầu tiên có next bằng null.", items: [...pile([T1], { ...o, tone: { "TXN-1": "active" }, topAt: null }), nul, size(0)] },
    { lines: [23, 27, 28], dur: 2400, say: "Gán top cho nút mới, tăng size lên 1. Lần nhập 15 chiếc đang ở đỉnh.", items: [...pile([T1], { ...o, tone: { "TXN-1": "hit" } }), nul, size(1)] },
    { lines: [27], dur: 2800, say: "Xuất 6 chiếc: nút mới được tạo với next trỏ vào top cũ. Lúc này top vẫn ở lần nhập.", items: [...pile([T1, T2], { ...o, tone: { "TXN-1": "hit", "TXN-2": "active" }, topAt: "TXN-1" }), nul, size(1)] },
    { lines: [27, 28, 29], dur: 2800, say: "Đổi top sang nút mới. Không nút nào phải dời chỗ nên push luôn mất O(1), dù ngăn xếp có 3 hay 3 triệu giao dịch.", items: [...pile([T1, T2], { ...o, tone: { "TXN-2": "hit" } }), nul, size(2)] },
  ];
}

/** 2. push, pop, peek theo LIFO. */
export function framesLifo(): Frame[] {
  const o = { x: 420, w: 250, base: 500, h: 82 } as const;
  const op = (t: string, tone: "ink" | "bad" = "ink"): Item => ({ k: "pill", id: "op", x: 790, y: 150, text: t, tone, size: 32 });
  const ret = (t: string): Item => ({ k: "text", id: "ret", x: 790, y: 212, text: t, size: 26, tone: "sub", anchor: "middle", weight: 600 });
  const out = (t: Tx, x = 790): Item => ({ k: "box", id: t.id, x, y: 330, w: 220, h: 82, d: 26, label: t.text, sub: t.id, size: 28, tone: "active", lift: 70, z: 12 });
  return [
    { lines: [23, 27, 28], dur: 2600, say: "Lần lượt push nhập 15, xuất 6, xuất 2. Giao dịch mới nhất nằm trên cùng.", items: [...pile([T1, T2, T3], o), op("push"), ret("size = 3")] },
    { lines: [41], dur: 2400, say: "peek xem đỉnh mà không lấy ra. Chương trình dùng peek để kiểm tra điều kiện trước khi hoàn tác.", items: [...pile([T1, T2, T3], { ...o, tone: { "TXN-3": "active" } }), op("peek"), ret("trả TXN-3, size = 3")] },
    { lines: [31, 35, 36, 37, 38], dur: 2800, say: "pop giữ lại dữ liệu ở đỉnh, chuyển top xuống nút kế rồi trả dữ liệu đó. Vào sau thì ra trước.", items: [...pile([T1, T2], o), out(T3), op("pop"), ret("trả TXN-3, size = 2")] },
    { lines: [31, 35, 36, 37, 38], dur: 2200, say: "Lần pop tiếp theo lấy đúng giao dịch xuất 6, tức giao dịch mới thứ nhì.", items: [...pile([T1], o), out(T2), op("pop"), ret("trả TXN-2, size = 1")] },
    { lines: [31, 35, 36, 37, 38], dur: 2000, say: "Lấy nốt lần nhập 15. top trở về null.", items: [...pile([], o), out(T1), op("pop"), ret("trả TXN-1, size = 0")] },
    { lines: [32, 33, 42], dur: 2800, say: "Trường hợp biên: pop khi rỗng trả null, không báo lỗi. Tầng nghiệp vụ dựa vào đó để trả mã 409.", items: [...pile([], o), op("pop", "bad"), ret("trả null")] },
  ];
}

/** 3. Nhập, xuất, chặn tồn âm rồi hoàn tác. Số liệu theo Hình 2.3 của báo cáo. */
export function framesUndo(): Frame[] {
  type Row = { id: string; t: string; undone?: boolean };
  const R1: Row = { id: "TXN-1", t: "Nhập 15" }, R2: Row = { id: "TXN-2", t: "Xuất 6" };
  const scene = (stock: number, st: Tx[], rows: Row[], rev: string, x: { stockTone?: Tone; tone?: Record<string, Tone>; err?: string; rowOn?: string } = {}): Item[] => [
    { k: "text", id: "h1", x: 118, y: 34, text: "Tồn kho", size: 24, weight: 700, tone: "ink", anchor: "middle" },
    { k: "box", id: "stock", x: 112, y: 128, w: 170, h: 130, d: 32, label: String(stock), sub: "Bàn phím", size: 58, tone: x.stockTone ?? "plain", z: 2 },
    { k: "text", id: "rv0", x: 118, y: 268, text: "Doanh thu", size: 22, tone: "sub", anchor: "middle" },
    { k: "text", id: "rv", x: 118, y: 306, text: rev, size: 28, weight: 700, tone: "ink", anchor: "middle" },
    { k: "text", id: "h2", x: 480, y: 34, text: "Ngăn xếp hoàn tác", size: 24, weight: 700, tone: "ink", anchor: "middle" },
    ...pile(st, { x: 500, w: 190, base: 440, h: 78, tone: x.tone }),
    { k: "text", id: "h3", x: 800, y: 34, text: "Lịch sử giao dịch", size: 24, weight: 700, tone: "ink", anchor: "middle" },
    ...rows.flatMap((r, i): Item[] => [
      { k: "slab", id: `rw${r.id}`, x: 660, y: 62 + i * 98, w: 284, h: 82, d: 0, tone: r.undone ? "dim" : x.rowOn === r.id ? "active" : "plain", z: 1 },
      { k: "text", id: `rt${r.id}`, x: 680, y: 96 + i * 98, text: `${r.id}  ${r.t}`, size: 24, weight: 700, tone: "ink", anchor: "start", strike: r.undone, z: 3 },
      { k: "text", id: `rs${r.id}`, x: 680, y: 128 + i * 98, text: r.undone ? "UNDONE" : "ACTIVE", size: 20, weight: 600, tone: r.undone ? "bad" : "pine", anchor: "start", z: 3 },
    ]),
    ...(x.err ? [{ k: "pill", id: "err", x: 480, y: 526, text: x.err, tone: "bad", size: 24 } as Item] : []),
  ];
  return [
    { lines: [172, 174], dur: 2000, say: "Bàn phím đang có 20 chiếc, giá 950.000 đồng. Ngăn xếp và lịch sử còn trống.", items: scene(20, [], [], "0 đ") },
    { lines: [172, 175, 177, 178, 179, 180, 181], dur: 2700, say: "Nhập 15: tồn thành 35. Giao dịch được ghi vào lịch sử rồi đẩy lên ngăn xếp.", items: scene(35, [T1], [R1], "0 đ", { stockTone: "active", tone: { "TXN-1": "active" }, rowOn: "TXN-1" }) },
    { lines: [80, 85, 175, 180, 181], dur: 2700, say: "Xuất 6: tồn còn 29, doanh thu 6 × 950.000 = 5.700.000 đồng.", items: scene(29, [T1, T2], [R1, R2], "5.700.000 đ", { stockTone: "active", tone: { "TXN-2": "active" }, rowOn: "TXN-2" }) },
    { lines: [81, 82, 83, 84], dur: 2900, say: "Thử xuất 30 khi chỉ còn 29. Điều kiện được kiểm tra trước, nên tồn, lịch sử và ngăn xếp đều giữ nguyên.", items: scene(29, [T1, T2], [R1, R2], "5.700.000 đ", { stockTone: "bad", err: "409: tồn kho không đủ để xuất" }) },
    { lines: [113, 114], dur: 2400, say: "Bấm hoàn tác: peek cho biết giao dịch mới nhất là lần xuất 6. Chưa lấy ra vội, còn phải kiểm tra điều kiện.", items: scene(29, [T1, T2], [R1, R2], "5.700.000 đ", { tone: { "TXN-2": "active" } }) },
    { lines: [141, 142, 143], dur: 2700, say: "Trả lại 6 chiếc, tồn về 35. Giao dịch đổi trạng thái sang UNDONE chứ không bị xóa.", items: scene(35, [T1, T2], [R1, { ...R2, undone: true }], "0 đ", { stockTone: "active", tone: { "TXN-2": "active" } }) },
    { lines: [144, 145], dur: 2800, say: "Mọi thứ hợp lệ mới pop khỏi ngăn xếp. Lịch sử vẫn đủ hai dòng. Sau đó Min Heap sửa vị trí theo tồn mới.", items: scene(35, [T1], [R1, { ...R2, undone: true }], "0 đ") },
    { lines: [113, 114, 141, 142, 143, 144, 145], dur: 2300, say: "Hoàn tác lần nữa thì đến lượt lần nhập 15. Tồn trở về 20 như ban đầu.", items: scene(20, [], [{ ...R1, undone: true }, { ...R2, undone: true }], "0 đ", { stockTone: "hit" }) },
    { lines: [115, 116], dur: 3000, say: "Ngăn xếp rỗng mà vẫn bấm hoàn tác thì trả lỗi 409. Dữ liệu không đổi.", items: scene(20, [], [{ ...R1, undone: true }, { ...R2, undone: true }], "0 đ", { err: "409: ngăn xếp hoàn tác đang rỗng" }) },
  ];
}
