import type { Box, Edge, Frame, Item, Tone } from "./types";
import { buildAvl, rangeTrace, type Node, type Product } from "./core.ts";
import raw from "../data/products24.json";

type Shape = { v: number; l?: Shape; r?: Shape };
const N = (v: number, l?: Shape, r?: Shape): Shape => ({ v, l, r });
const height = (s?: Shape): number => (s ? 1 + Math.max(height(s.l), height(s.r)) : 0);
const bf = (s: Shape) => height(s.l) - height(s.r);

interface Opt { x0: number; dx: number; y0: number; dy: number; w: number; h: number; size: number; order: number[]; tone?: Record<number, Tone>; showBf?: boolean; badges?: Record<number, string>; prefix?: string; edgeTone?: Record<number, Edge["tone"]> }
/** Vẽ cây: hoành độ theo thứ tự duyệt giữa, tung độ theo tầng. Nút giữ id cố định nên phép xoay hiện thành chuyển động. */
function draw(s: Shape, o: Opt): Item[] {
  const p = o.prefix ?? "n"; const items: Item[] = [];
  const go = (n: Shape | undefined, d: number, parent?: number) => {
    if (!n) return;
    const x = o.x0 + o.order.indexOf(n.v) * o.dx; const y = o.y0 + d * o.dy; const b = bf(n);
    const box: Box = { k: "box", id: `${p}${n.v}`, x, y, w: o.w, h: o.h, d: 16, label: String(n.v), size: o.size, tone: o.tone?.[n.v] ?? "plain", z: 2 };
    if (o.badges?.[n.v]) { box.note = o.badges[n.v]; box.noteTone = "plain"; }
    else if (o.showBf) { box.note = b > 0 ? `+${b}` : String(b); box.noteTone = Math.abs(b) > 1 ? "bad" : "ok"; }
    items.push(box);
    if (parent !== undefined) items.push({ k: "edge", id: `${p}e${n.v}`, a: `${p}${parent}`, b: `${p}${n.v}`, kind: "tree", tone: o.edgeTone?.[n.v] ?? "plain", z: 1 });
    go(n.l, d + 1, n.v); go(n.r, d + 1, n.v);
  };
  go(s, 0);
  return items;
}

/** 1. Phép xoay phải từng dòng lệnh, có nhánh giữa đổi cha. */
export function framesXoay(): Frame[] {
  const before = N(400, N(200, N(100, N(50)), N(300)), N(500)); const after = N(200, N(100, N(50)), N(400, N(300), N(500)));
  const o: Opt = { x0: 110, dx: 148, y0: 84, dy: 122, w: 104, h: 62, size: 32, order: [50, 100, 200, 300, 400, 500], showBf: true };
  const unit: Item = { k: "text", id: "u", x: 945, y: 545, text: "Khóa là giá, nghìn đồng. Số ở góc là hệ số cân bằng.", size: 20, tone: "sub", anchor: "end" };
  return [
    { lines: [67], dur: 2800, say: "Vừa chèn 50 nên nhánh trái của 400 cao 3, nhánh phải cao 1. Hệ số cân bằng bằng +2, phải xoay phải quanh y = 400.", items: [...draw(before, { ...o, tone: { 400: "bad", 50: "active" } }), unit] },
    { lines: [68], dur: 2000, say: "x là con trái của y. Đây sẽ là gốc mới.", items: [...draw(before, { ...o, tone: { 400: "bad", 200: "active" }, badges: { 200: "x", 400: "y" } }), unit] },
    { lines: [69], dur: 2400, say: "Giữ lại nhánh giữa, tức con phải của x. Nút 300 lớn hơn 200 và nhỏ hơn 400.", items: [...draw(before, { ...o, tone: { 400: "bad", 200: "active", 300: "hit" }, badges: { 200: "x", 400: "y", 300: "middle" } }), unit] },
    { lines: [70, 71], dur: 3000, say: "y xuống làm con phải của x, nhánh giữa chuyển sang làm con trái của y. Chỉ hai tham chiếu thay đổi.", items: [...draw(after, { ...o, tone: { 200: "active", 300: "hit" }, badges: { 200: "x", 400: "y", 300: "middle" }, edgeTone: { 400: "active", 300: "active" } }), unit] },
    { lines: [72, 73], dur: 2600, say: "Tính lại chiều cao, y trước rồi mới đến x, vì y đã nằm dưới x.", items: [...draw(after, { ...o, tone: { 200: "active", 400: "active" } }), unit] },
    { lines: [74, 78, 79, 80, 81, 82, 83, 84, 85], dur: 3200, say: "Trả về gốc mới. Duyệt giữa vẫn là 50, 100, 200, 300, 400, 500. Xoay trái là ảnh gương của phép này, mỗi phép mất O(1).", items: [...draw(after, { ...o, tone: { 200: "hit" } }), unit] },
  ];
}

/** 2. Bốn trường hợp mất cân bằng, đặt cạnh nhau. */
export function framesCanBang(): Frame[] {
  const cases = [
    { id: "LL", x: 8, s: [N(300, N(200, N(100))), N(200, N(100), N(300))], how: "1 lần xoay" },
    { id: "LR", x: 248, s: [N(300, N(100, undefined, N(200))), N(300, N(200, N(100))), N(200, N(100), N(300))], how: "2 lần xoay" },
    { id: "RR", x: 488, s: [N(100, undefined, N(200, undefined, N(300))), N(200, N(100), N(300))], how: "1 lần xoay" },
    { id: "RL", x: 728, s: [N(100, undefined, N(300, N(200))), N(100, undefined, N(200, undefined, N(300))), N(200, N(100), N(300))], how: "2 lần xoay" },
  ];
  const scene = (st: number[], focus: number, tones: Record<number, Tone> = {}): Item[] => cases.flatMap((c, i) => {
    const done = st[i] === c.s.length - 1; const s = c.s[st[i]];
    return [
      { k: "zone", id: `z${c.id}`, x: c.x, y: 78, w: 224, h: 430, tone: focus === i ? "soft" : "plain", z: 0 } as Item,
      { k: "pill", id: `p${c.id}`, x: c.x + 112, y: 40, text: c.id, tone: focus === i ? "tape" : done ? "pine" : "ink", size: 28 } as Item,
      ...draw(s, { x0: c.x + 38, dx: 70, y0: 150, dy: 118, w: 62, h: 50, size: 24, order: [100, 200, 300], showBf: true, prefix: c.id, tone: focus === i ? tones : done ? { 200: "hit" } : {} }),
      { k: "text", id: `t${c.id}`, x: c.x + 112, y: 486, text: done ? c.how : "", size: 22, tone: "sub", anchor: "middle", weight: 600 } as Item,
    ];
  });
  return [
    { lines: [89, 90, 91], dur: 3000, say: "Sau khi chèn hoặc xóa, đi ngược về gốc và tính hệ số cân bằng của từng nút. Cả bốn cây dưới đây đều lệch 2.", items: scene([0, 0, 0, 0], -1) },
    { lines: [92, 98, 99], dur: 2800, say: "LL: lệch trái và con trái cũng nghiêng trái. Một phép xoay phải tại 300.", items: scene([1, 0, 0, 0], 0, { 200: "active" }) },
    { lines: [92, 93, 94, 95], dur: 2800, say: "LR: con trái nghiêng phải. Xoay trái tại 100 trước để đưa về dạng LL.", items: scene([1, 1, 0, 0], 1, { 200: "active" }) },
    { lines: [96], dur: 2200, say: "Sau đó xoay phải tại 300.", items: scene([1, 2, 0, 0], 1, { 200: "active" }) },
    { lines: [101, 107, 108], dur: 2600, say: "RR: đối xứng với LL. Một phép xoay trái tại 100.", items: scene([1, 2, 1, 0], 2, { 200: "active" }) },
    { lines: [101, 102, 103, 104], dur: 2800, say: "RL: con phải nghiêng trái. Xoay phải tại 300 trước để đưa về dạng RR.", items: scene([1, 2, 1, 1], 3, { 200: "active" }) },
    { lines: [105], dur: 2200, say: "Sau đó xoay trái tại 100.", items: scene([1, 2, 1, 2], 3, { 200: "active" }) },
    { lines: [110], dur: 3000, say: "Bốn trường hợp đều về cùng một cây cân bằng có gốc 200. Nhờ vậy chiều cao cây luôn là O(log n).", items: scene([1, 2, 1, 2], -1) },
  ];
}

/** 3. Tìm khoảng giá 500 đến 950 nghìn trên cây 24 sản phẩm thật của bộ minh họa. */
export function framesKhoang(): Frame[] {
  const root = buildAvl(raw as Product[]); const MIN = 500_000, MAX = 950_000;
  const order: Node[] = []; const depth = new Map<string, number>(); const parent = new Map<string, string>();
  const go = (n: Node | null, d: number, p?: string) => { if (!n) return; depth.set(n.p.sku, d); if (p) parent.set(n.p.sku, p); go(n.left, d + 1, n.p.sku); order.push(n); go(n.right, d + 1, n.p.sku); };
  go(root, 0);
  const tr = rangeTrace(root, MIN, MAX); const px = (i: number) => 38 + i * 38.2;
  const under = (n: Node | null, out: Set<string>) => { if (!n) return; out.add(n.p.sku); under(n.left, out); under(n.right, out); };
  const scene = (cur: string | null, seen: Set<string>, got: string[], cut: Set<string>): Item[] => {
    const items: Item[] = [
      { k: "pill", id: "rg", x: 14, y: 34, text: "500 đến 950 nghìn đồng", tone: "tape", anchor: "start", size: 24 },
      { k: "text", id: "vs", x: 946, y: 42, text: `Đã thăm ${seen.size} / 24 nút`, size: 26, weight: 700, tone: "ink", anchor: "end" },
      { k: "slab", id: "tray", x: 14, y: 540, w: 916, h: 10, d: 18, tone: "pine" },
    ];
    order.forEach((n, i) => {
      const s = n.p.sku; const tone: Tone = s === cur ? "active" : got.includes(s) ? "hit" : cut.has(s) ? "ghost" : seen.has(s) ? "steel" : "plain";
      items.push({ k: "box", id: s, x: px(i), y: 98 + depth.get(s)! * 68, w: 60, h: 36, d: 10, label: (n.p.price / 1000).toLocaleString("vi-VN"), size: 20, tone, z: 2 });
      const p = parent.get(s); if (p) items.push({ k: "edge", id: `e${s}`, a: p, b: s, kind: "tree", tone: cut.has(s) ? "dim" : seen.has(s) ? "active" : "plain", z: 1 });
    });
    got.forEach((s, i) => { const src = order.findIndex((n) => n.p.sku === s); items.push({ k: "box", id: `r${s}`, x: 70 + i * 128, y: 516, w: 96, h: 42, d: 14, label: (order[src].p.price / 1000).toLocaleString("vi-VN"), size: 24, tone: "hit", from: [px(src), 98 + depth.get(s)! * 68], z: 4 }); });
    return items;
  };
  const f: Frame[] = []; const seen = new Set<string>(), cut = new Set<string>(); const got: string[] = [];
  f.push({ lines: [209], dur: 2800, say: "Cây AVL của 24 sản phẩm trong bộ minh họa, khóa là giá tính bằng nghìn đồng. Tìm giá từ 500 đến 950, bắt đầu từ gốc 460.", items: scene(null, new Set(), [], new Set()) });
  for (const e of tr.events) {
    const s = e.node.p.sku; const g = (e.node.p.price / 1000).toLocaleString("vi-VN"); seen.add(s);
    if (e.skipLeft) under(e.node.left, cut);
    if (e.skipRight) under(e.node.right, cut);
    if (e.added) got.push(s);
    const say = e.skipLeft ? `${g} nhỏ hơn 500: bỏ cả nhánh trái, chỉ đi sang phải.`
      : e.skipRight ? `${g} lớn hơn 950: bỏ cả nhánh phải, chỉ đi sang trái.`
      : e.added ? `${g} nằm trong khoảng: thêm vào kết quả.` : `${g} nằm trong khoảng: đi hết nhánh trái trước, vì bên trái có giá nhỏ hơn.`;
    f.push({ lines: e.lines, dur: 1150, say, items: scene(s, new Set(seen), [...got], new Set(cut)) });
  }
  f.push({ lines: [214, 217, 220], dur: 3600, say: `Lấy đủ ${tr.found.length} sản phẩm theo giá tăng dần, chỉ thăm ${tr.visited} trên 24 nút và không cần sắp xếp lại. Chi phí O(log n + k).`, items: scene(null, seen, got, cut) });
  return f;
}
