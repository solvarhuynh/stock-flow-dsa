import type { Box, Frame, Item, Tone } from "./types";
import { buildHeap, cmpStock, topK, type Product } from "./core.ts";
import raw from "../data/products24.json";

const HEAP = buildHeap(raw as Product[]);
const short = (p: Product) => "SF-" + p.sku.slice(-2);
const SHOW = 15;
const pos = (i: number): [number, number] => { const d = Math.floor(Math.log2(i + 1)); const n = 2 ** d; const j = i - (n - 1); return [18 + (924 / n) * (j + 0.5), 56 + d * 108]; };

interface Opt { tone?: Record<number, Tone>; edge?: number[]; arr?: boolean }
/** Cây 15 vị trí đầu, phía dưới là chính mảng đó. */
function tree(h: Product[], o: Opt = {}): Item[] {
  const items: Item[] = [];
  for (let i = 0; i < SHOW; i++) {
    const [x, y] = pos(i); const p = h[i];
    const b: Box = { k: "box", id: p.sku, x, y, w: 94, h: 62, d: 15, label: String(p.stock), sub: short(p), size: 28, tone: o.tone?.[i] ?? "plain", z: 2 };
    items.push(b);
    if (i > 0) items.push({ k: "edge", id: `e${i}`, a: h[(i - 1) >> 1].sku, b: p.sku, kind: "tree", tone: o.edge?.includes(i) ? "active" : "plain", z: 1 });
  }
  if (o.arr !== false) {
    for (let i = 0; i < SHOW; i++) {
      const x = 46 + i * 62; const t = o.tone?.[i];
      items.push({ k: "slab", id: `a${i}`, x: x - 28, y: 466, w: 57, h: 46, d: 0, tone: t === "active" || t === "bad" ? "active" : t === "hit" ? "pine" : "plain", z: 1 });
      items.push({ k: "text", id: `v${i}`, x, y: 497, text: String(h[i].stock), size: 22, weight: 700, tone: t === "hit" ? "light" : "ink", anchor: "middle", z: 3 });
      items.push({ k: "text", id: `i${i}`, x, y: 538, text: `[${i}]`, size: 18, tone: "sub", anchor: "middle" });
    }
  }
  return items;
}
const swap = (h: Product[], i: number, j: number) => { const c = [...h]; [c[i], c[j]] = [c[j], c[i]]; return c; };
const change = (h: Product[], i: number, stock: number) => h.map((p, k) => (k === i ? { ...p, stock } : p));

/** 1. Xuất hết 117 đệm ghế: tồn về 0, nút đi lên. */
export function framesLen(): Frame[] {
  const f: Frame[] = []; let h: Product[] = HEAP; let i = 6;
  f.push({ lines: [133], dur: 3000, say: "Heap lưu trong mảng: cha của ô i là (i − 1) / 2, hai con là 2i + 1 và 2i + 2. Nút cha luôn có tồn không lớn hơn nút con.", items: tree(h) });
  h = change(h, i, 0);
  f.push({ lines: [133, 134], dur: 2600, say: "Xuất hết 117 chiếc của SF-14, tồn về 0. Nút ở ô 6 giờ nhỏ hơn cha nên phải vun lên.", items: tree(h, { tone: { 6: "bad" } }) });
  while (i > 0) {
    const p = (i - 1) >> 1; const less = cmpStock(h[i], h[p]) < 0; const tie = h[i].stock === h[p].stock;
    f.push({ lines: less ? [135, 136] : [135, 136, 137], dur: 2600, say: `Cha của ô ${i} là (${i} − 1) / 2 = ${p}. ${tie ? `Hai tồn cùng bằng ${h[i].stock} nên so tiếp mã: ${short(h[i])} đứng trước ${short(h[p])}.` : `So tồn: ${h[i].stock} nhỏ hơn ${h[p].stock}.`}`, items: tree(h, { tone: { [i]: "active", [p]: "steel" }, edge: [i] }) });
    if (!less) break;
    h = swap(h, i, p);
    f.push({ lines: [139, 140, 165, 166, 167, 168, 169, 170], dur: 2300, say: `Đổi chỗ ô ${i} với ô ${p}, đồng thời ghi lại vị trí mới của cả hai mã trong bảng vị trí.`, items: tree(h, { tone: { [p]: "active", [i]: "steel" }, edge: [i] }) });
    i = p;
  }
  f.push({ lines: [134, 142], dur: 3000, say: "Đã tới ô 0 nên dừng. Chỉ đi trên một đường từ lá về gốc, nhiều nhất O(log n) lần đổi chỗ.", items: tree(h, { tone: { 0: "hit" } }) });
  return f;
}

/** 2. Nhập 300 thảm tập yoga: gốc tăng tồn, nút đi xuống. */
export function framesXuong(): Frame[] {
  const f: Frame[] = []; let h: Product[] = HEAP; let i = 0;
  f.push({ lines: [145], dur: 2400, say: "SF-22 đang hết hàng nên nằm ở gốc. Kho vừa nhập thêm 300 chiếc.", items: tree(h, { tone: { 0: "hit" } }) });
  h = change(h, 0, 300);
  f.push({ lines: [145, 146], dur: 2200, say: "Tồn của gốc thành 300, lớn hơn cả hai con. Phải vun xuống.", items: tree(h, { tone: { 0: "bad" } }) });
  for (;;) {
    const l = 2 * i + 1, r = 2 * i + 2; let s = i;
    if (cmpStock(h[l], h[s]) < 0) s = l;
    if (cmpStock(h[r], h[s]) < 0) s = r;
    if (l >= SHOW) {
      f.push({ lines: [150, 153, 156, 157], dur: 3400, say: `Hai con ở ô ${l} và ${r} (tồn ${h[l].stock} và ${h[r].stock}) đều lớn hơn 300 nên dừng. Gốc mới là SF-10, tồn 4. Chi phí O(log n).`, items: tree(h, { tone: { [i]: "hit", 0: "hit" } }) });
      break;
    }
    const tie = h[l].stock === h[r].stock;
    f.push({ lines: s === l ? [147, 148, 149, 150, 151] : [147, 148, 150, 153, 154], dur: 2800, say: `Hai con của ô ${i} là ô ${l} (tồn ${h[l].stock}) và ô ${r} (tồn ${h[r].stock}). ${tie ? `Bằng nhau nên chọn mã nhỏ hơn là ${short(h[s])}.` : `Chọn con nhỏ hơn là ô ${s}.`}`, items: tree(h, { tone: { [i]: "active", [l]: s === l ? "steel" : "plain", [r]: s === r ? "steel" : "plain" }, edge: [l, r] }) });
    h = swap(h, i, s);
    f.push({ lines: [159, 160], dur: 2000, say: `Đổi chỗ với ô ${s}. Phải chọn con nhỏ hơn, nếu không nút vừa lên sẽ lớn hơn anh em của nó.`, items: tree(h, { tone: { [s]: "active", [i]: "steel" }, edge: [s] }) });
    i = s;
  }
  return f;
}

/** 3. Top 3 bằng heap phụ, heap chính giữ nguyên. */
export function framesTopK(): Frame[] {
  const f: Frame[] = []; const { steps, result } = topK(HEAP, 3);
  const scene = (aux: number[], got: number, tone: Record<number, Tone>, act = -1): Item[] => [
    ...tree(HEAP, { arr: false, tone }),
    { k: "zone", id: "za", x: 14, y: 424, w: 452, h: 128, label: "Heap phụ: chỉ số ứng viên", tone: "soft", z: 0 },
    { k: "zone", id: "zr", x: 486, y: 424, w: 460, h: 128, label: "Kết quả Top 3", tone: "soft", z: 0 },
    ...aux.map((ix, j): Item => ({ k: "box", id: `x${ix}`, x: 66 + j * 86, y: 512, w: 62, h: 46, d: 13, label: `[${ix}]`, size: 24, tone: ix === act ? "active" : "plain", from: pos(ix), z: 4 })),
    ...result.slice(0, got).map((p, j): Item => ({ k: "box", id: `r${p.sku}`, x: 552 + j * 142, y: 510, w: 112, h: 56, d: 15, label: String(p.stock), sub: short(p), size: 24, tone: "hit", from: pos(steps[j].best), z: 4 })),
  ];
  const picked = (n: number): Record<number, Tone> => Object.fromEntries(steps.slice(0, n).map((s) => [s.best, "hit" as Tone]));
  const cand = (a: number[]) => Object.fromEntries(a.map((x) => [x, "active" as Tone]));
  f.push({ lines: [20, 21, 22, 23], dur: 2800, say: "Cần 3 sản phẩm tồn thấp nhất. Rút gốc ba lần thì lấy được, nhưng làm hỏng heap đang dùng.", items: scene([], 0, {}) });
  f.push({ lines: [27, 28, 29], dur: 2600, say: "Tạo heap phụ chứa chỉ số, không chứa sản phẩm. Ban đầu chỉ có ô 0, tức gốc của heap chính.", items: scene([0], 0, { 0: "active" }, 0) });
  steps.forEach((s, j) => {
    const p = HEAP[s.best]; const c = s.before.map((ix) => HEAP[ix].stock); const tie = c.length > 1 && c.every((v) => v === c[0]);
    f.push({ lines: j === 0 ? [30, 31, 32, 37] : [30, 31, 32, 33, 34, 35, 37], dur: 2700, say: `Lấy ứng viên nhỏ nhất: ô ${s.best}, ${short(p)}, tồn ${p.stock}.${tie ? " Ba ứng viên cùng tồn 6 nên chọn mã nhỏ nhất." : ""}`, items: scene(s.afterTake, j + 1, { ...picked(j + 1), ...cand(s.afterTake) }) });
    f.push({ lines: [38, 39, 40, 41, 42, 44, 45, 46], dur: 2400, say: `Đưa hai con của ô ${s.best} vào heap phụ: ô ${s.pushed.join(" và ")}. Phần tử nhỏ tiếp theo chỉ có thể nằm trong các ứng viên này.`, items: scene(s.after, j + 1, { ...picked(j + 1), ...cand(s.after) }) });
  });
  f.push({ lines: [30, 49], dur: 3400, say: "Đủ 3 sản phẩm thì dừng. Heap chính không đổi ô nào. Heap phụ nhận nhiều nhất 2k + 1 phần tử nên chi phí là O(k log k).", items: scene(steps[2].after, 3, picked(3)) });
  return f;
}
