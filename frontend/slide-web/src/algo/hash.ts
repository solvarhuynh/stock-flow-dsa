import type { Box, Frame, Item, Slab, Tone } from "./types";
import { bucketOf, chainInsert, computeHash, emptyTable, nextPrime } from "./core.ts";

const vi = (n: number | bigint) => n.toLocaleString("vi-VN");
const SEED = ["SF-0Q0Q", "SF-100Q", "SF-LAMP"]; // thứ tự thêm của phòng thực hành
const T4 = SEED.reduce((t, k) => chainInsert(t, k), emptyTable(4));
const M2 = nextPrime(4 * 2 + 1);

interface RackOpt { x: number; y: number; row: number; w: number; bh: number; bw: number; gap: number; tone?: Record<string, Tone>; on?: number; onTone?: Slab["tone"]; prefix?: string; size?: number; dim?: boolean }
/** Kệ hàng: mỗi tầng là một ô của bảng băm, thùng trên tầng là chuỗi liên kết. */
export function rack(table: string[][], o: RackOpt): Item[] {
  const items: Item[] = []; const p = o.prefix ?? "k";
  table.forEach((chain, i) => {
    const y = o.y + o.row * (i + 1);
    items.push({ k: "slab", id: `${p}-s${i}`, x: o.x, y, w: o.w, h: 9, d: 26, label: String(i), labelSize: o.size ?? 26, tone: o.dim ? "dim" : o.on === i ? (o.onTone ?? "active") : "plain", z: 0 });
    chain.forEach((key, j) => {
      items.push(carton(key, o.x + 62 + o.bw / 2 + j * (o.bw + o.gap), y - o.bh / 2 - 4, o.bw, o.bh, o.tone?.[key] ?? (o.dim ? "dim" : "plain"), (o.size ?? 26) - 2));
      if (j > 0) items.push({ k: "edge", id: `n-${chain[j - 1]}`, a: chain[j - 1], b: key, kind: "next", tone: o.dim ? "dim" : "plain", z: 1 });
    });
  });
  return items;
}
const carton = (id: string, x: number, y: number, w: number, h: number, tone: Tone = "plain", size = 24): Box => ({ k: "box", id, x, y, w, h, d: 18, label: id, size, tone, z: 2 });

/** 1. Chuẩn hóa mã, tính djb2 rồi lấy phần dư. */
export function framesBam(): Frame[] {
  const key = "SF-LAMP"; const m = 4; const f: Frame[] = [];
  const bays = (on = -1): Item[] => Array.from({ length: m }, (_, i): Item => ({ k: "slab", id: `b${i}`, x: 170 + i * 165, y: 500, w: 140, h: 12, d: 34, label: `ô ${i}`, labelSize: 24, tone: on === i ? "active" : "plain" }));
  const letters = (act: number, done: number): Item[] => [...key].map((ch, i): Item => ({ k: "box", id: `c${i}`, x: 132 + i * 115, y: 150, w: 84, h: 78, d: 20, label: ch, size: 40, sub: String(ch.charCodeAt(0)), tone: i === act ? "active" : i < done ? "hit" : "plain", delay: i * 45, z: 2 }));
  f.push({ lines: [32, 33], dur: 2600, say: "Nhân viên gõ “ sf-lamp ” có dấu cách và chữ thường. Hàm normalizeKey bỏ khoảng trắng hai đầu và viết hoa.",
    items: [{ k: "box", id: "raw", x: 480, y: 150, w: 330, h: 96, d: 26, label: "␣sf-lamp␣", size: 44, tone: "plain", z: 2 }, ...bays()] });
  let h = 5381n;
  const line = (id: string, y: number, text: string, size: number, tone: "ink" | "sub"): Item => ({ k: "text", id, x: 480, y, text, size, tone, anchor: "middle", weight: tone === "ink" ? 700 : 500 });
  f.push({ lines: [37, 38], dur: 2200, say: "Mã đã chuẩn hóa là SF-LAMP. Số dưới mỗi ký tự là mã Unicode của nó. h bắt đầu từ 5381.",
    items: [...letters(-1, 0), line("cur", 318, "h = 5.381", 44, "ink"), ...bays()] });
  [...key].forEach((ch, i) => {
    const prev = h; h = computeHash(key.slice(0, i + 1));
    f.push({ lines: [39, 40], dur: i < 2 ? 1700 : 900, say: `Ký tự “${ch}”: nhân h cũ với 33 rồi cộng ${ch.charCodeAt(0)}. Phép (h << 5) + h chính là h × 33.`,
      items: [...letters(i, i), line("prev", 268, `${vi(prev)} × 33 + ${ch.charCodeAt(0)}`, 30, "sub"), line("cur", 318, `h = ${vi(h)}`, 44, "ink"), ...bays()] });
  });
  const idx = bucketOf(key, m);
  f.push({ lines: [42, 45, 46], dur: 3000, say: `Bỏ bit dấu rồi chia lấy dư cho số ô: ${vi(h)} mod ${m} = ${idx}. Biết ngay ô cần đến mà không phải duyệt kho.`,
    items: [line("prev", 88, `h = ${vi(h)}`, 38, "ink"), line("cur", 150, `h mod ${m} = ${idx}`, 52, "ink"), { ...carton(key, 170 + idx * 165 + 74, 452, 122, 72, "active", 25), from: [480, 260], lift: 40 }, ...bays(idx)] });
  return f;
}

/** 2. Tìm mã: đến đúng ô rồi so sánh từng nút trong chuỗi. */
export function framesTim(): Frame[] {
  const o: RackOpt = { x: 60, y: 40, row: 112, w: 760, bh: 66, bw: 166, gap: 54 };
  const f: Frame[] = []; const key = "SF-0Q0Q"; const chain = T4[1]; const h = computeHash(key);
  const ask = (k: string, tone: "tape" | "bad" | "pine" = "tape"): Item => ({ k: "pill", id: "ask", x: 60, y: 40, text: `Tìm ${k}`, tone, anchor: "start", size: 28 });
  const cnt = (n: number): Item => ({ k: "text", id: "cnt", x: 846, y: 48, text: `${n} phép so sánh`, size: 26, anchor: "end", tone: "sub", weight: 600 });
  f.push({ lines: [65, 66], dur: 2200, say: "Bảng 4 ô đang giữ ba sản phẩm và cả ba cùng rơi vào ô 1. Cần tìm SF-0Q0Q.", items: [ask(key), cnt(0), ...rack(T4, o)] });
  f.push({ lines: [55, 56], dur: 2200, say: `${vi(h)} mod 4 = 1. Chỉ mở ô 1, ba ô còn lại không động tới.`, items: [ask(key), cnt(0), ...rack(T4, { ...o, on: 1 })] });
  chain.forEach((k, i) => {
    const hit = k === key; const tone: Record<string, Tone> = {};
    chain.forEach((c, j) => { if (j < i) tone[c] = "dim"; }); tone[k] = hit ? "hit" : "active";
    const say = hit ? "Trùng mã nên trả về nút này. Tổng cộng 3 phép so sánh, vì chuỗi dài 3."
      : k === "SF-100Q" ? "SF-100Q có cùng giá trị băm với SF-0Q0Q nhưng chuỗi ký tự khác nhau. Vì vậy phải so bằng equals, không chỉ so h."
      : `So với ${k}: khác mã, đi tiếp theo current.next.`;
    f.push({ lines: hit ? [58, 59, 67] : [57, 58], dur: 2600, say, items: [ask(key, hit ? "pine" : "tape"), cnt(i + 1), ...rack(T4, { ...o, on: 1, tone, onTone: hit ? "pine" : "active" })] });
  });
  const all: Record<string, Tone> = Object.fromEntries(chain.map((c) => [c, "dim"]));
  f.push({ lines: [57, 62, 67], dur: 2800, say: "Tìm một mã chưa có, ví dụ SF-HUB7: cũng vào ô 1, đi hết chuỗi mà không gặp thì trả null.", items: [ask("SF-HUB7", "bad"), cnt(3), ...rack(T4, { ...o, on: 1, onTone: "bad", tone: all })] });
  return f;
}

/** 3. Thêm mã: kiểm tra trùng, kiểm tra hệ số tải, chèn đầu chuỗi. */
export function framesThem(): Frame[] {
  const key = "SF-HUB7"; const f: Frame[] = [];
  const o: RackOpt = { x: 60, y: 96, row: 100, w: 640, bh: 60, bw: 146, gap: 44, size: 25 };
  const o11: RackOpt = { x: 60, y: 14, row: 48, w: 640, bh: 34, bw: 124, gap: 40, size: 21 };
  const meter = (n: number, m: number, bad = false): Item => ({ k: "meter", id: "lf", x: 745, y: 250, w: 170, value: n / m, limit: 0.75, max: 1.05, bad, text: `${n} / ${m} = ${(n / m).toLocaleString("vi-VN", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}` });
  const wait = (tone: Tone = "active"): Item => ({ ...carton(key, 830, 100, 146, 60, tone, 25) });
  f.push({ lines: [96, 97, 98, 99], dur: 2400, say: "Thêm SF-HUB7. Trước hết tìm xem mã này đã có trong bảng chưa.", items: [wait(), ...rack(T4, { ...o, on: 1 }), meter(3, 4)] });
  f.push({ lines: [100, 101, 102, 103], dur: 2200, say: "Nếu mã đã có thì chỉ thay giá trị và dừng ở đây. SF-HUB7 chưa có nên đi tiếp.", items: [wait(), ...rack(T4, o), meter(3, 4)] });
  f.push({ lines: [105], dur: 2800, say: "Hệ số tải nếu thêm phần tử thứ tư: 4 / 4 = 1,00, vượt ngưỡng 0,75.", items: [wait(), ...rack(T4, o), meter(4, 4, true)] });
  f.push({ lines: [106], dur: 2600, say: `Cấp bảng mới trước khi chèn: 4 × 2 + 1 = 9, số nguyên tố nhỏ nhất từ 9 trở lên là ${M2}.`, items: [wait(), ...rack(T4, { ...o, dim: true }), meter(4, 4, true), { k: "pill", id: "np", x: 830, y: 410, text: `nextPrime(9) = ${M2}`, tone: "ink", size: 22 }] });
  let t = emptyTable(M2); for (const c of T4) for (const k of c) t = chainInsert(t, k);
  f.push({ lines: [108], dur: 2400, say: "Bảng đã có 11 ô nên phải tính lại vị trí: h của SF-HUB7 mod 11 = 0.", items: [wait(), ...rack(t, { ...o11, on: 0 }), meter(3, M2)] });
  const t2 = chainInsert(t, key);
  f.push({ lines: [109, 110, 111], dur: 3000, say: "Nút mới trỏ tới đầu chuỗi cũ rồi trở thành đầu chuỗi. Hệ số tải còn 4 / 11 = 0,36.", items: [...rack(t2, { ...o11, on: 0, onTone: "pine", tone: { [key]: "hit" } }).map((it) => (it.id === key ? { ...it, lift: 30 } as Item : it)), meter(4, M2)] });
  return f;
}

/** 4. Băm lại: rải từng nút sang bảng lớn hơn. */
export function framesRehash(): Frame[] {
  const f: Frame[] = [];
  const left: RackOpt = { x: 10, y: 60, row: 100, w: 470, bh: 46, bw: 108, gap: 30, size: 21, prefix: "old" };
  const right: RackOpt = { x: 545, y: 14, row: 48, w: 390, bh: 34, bw: 108, gap: 32, size: 20, prefix: "new" };
  const cap = (a: string, b: string): Item[] => [{ k: "text", id: "ca", x: 10, y: 40, text: a, size: 24, weight: 700, tone: "ink", anchor: "start" }, { k: "text", id: "cb", x: 545, y: 24, text: b, size: 24, weight: 700, tone: "pine", anchor: "start" }];
  let oldT = T4.map((c) => [...c]); let newT = emptyTable(M2);
  f.push({ lines: [139, 140, 141], dur: 2400, say: "Cấp mảng mới 11 ô, còn trống. Bảng cũ 4 ô vẫn giữ nguyên ba sản phẩm trong ô 1.", items: [...cap("Bảng cũ, m = 4", "Bảng mới, m = 11"), ...rack(oldT, { ...left, on: 1 }), ...rack(newT, right)] });
  for (const key of T4[1]) {
    const rest = oldT[1].slice(1); const idx = bucketOf(key, M2);
    oldT = oldT.map((c, i) => (i === 1 ? rest : c)); newT = chainInsert(newT, key);
    const say = key === "SF-LAMP" ? "Giữ lại next = SF-100Q để không mất phần còn lại của chuỗi, rồi đưa SF-LAMP sang ô 3."
      : key === "SF-100Q" ? "SF-100Q: h mod 11 = 4, chèn vào đầu ô 4."
      : "SF-0Q0Q cũng vào ô 4 và đứng trước SF-100Q, vì luôn chèn ở đầu chuỗi.";
    f.push({ lines: [145, 146, 147, 148, 149], dur: 2700, say,
      items: [...cap("Bảng cũ, m = 4", "Bảng mới, m = 11"), ...rack(oldT, { ...left, on: 1 }), ...rack(newT, { ...right, on: idx, tone: { [key]: "active" } }).map((it) => (it.id === key ? { ...it, lift: 60, z: 5 } as Item : it))] });
  }
  f.push({ lines: [152, 153, 154], dur: 3200, say: "Thay bảng cũ bằng bảng mới. Hai mã trùng hẳn giá trị băm vẫn chung ô, dù bảng lớn đến đâu. Một lần băm lại mất O(n + m).",
    items: [...cap("Bảng cũ được bỏ", "Bảng đang dùng, m = 11"), ...rack(emptyTable(4), { ...left, dim: true }), ...rack(newT, { ...right, on: 4, onTone: "pine", tone: { "SF-0Q0Q": "hit", "SF-100Q": "hit" } })] });
  return f;
}
