import type { Frame, Item, Tone } from "./types";

/** Một sản phẩm, ba chỉ mục. Vị trí lấy từ bộ 24 sản phẩm: bảng băm 37 ô, cây AVL và heap chỉ vẽ phần có SF-000010. */
export function framesChiMuc(): Frame[] {
  const node = (id: string, x: number, y: number, label: string, me: boolean): Item => ({ k: "box", id, x, y, w: 68, h: 40, d: 13, label, size: 22, tone: me ? "active" : "plain", z: me ? 5 : 3, lift: me ? 34 : 0 });
  const link = (a: string, b: string): Item => ({ k: "edge", id: `e-${b}`, a, b, kind: "tree", z: 2 });
  const hash: Item[] = [["…23"], ["…24", "…10"], ["…11"], ["…12"]].flatMap((row, i): Item[] => [
    { k: "text", id: `hn${i}`, x: 74, y: 76 + i * 68, text: String(32 + i), size: 24, weight: 700, tone: "ink", anchor: "end" },
    { k: "slab", id: `hs${i}`, x: 94, y: 72 + i * 68, w: 380, h: 7, d: 18, z: 1 },
    ...row.map((t, c) => node(`h${t}`, 160 + c * 124, 50 + i * 68, t, t === "…10")),
  ]);
  hash.push({ k: "edge", id: "hl", a: "h…24", b: "h…10", kind: "next", z: 2 });
  const order = [245, 285, 405, 460, 480, 560, 900, 920, 975, 1340];
  const avl = (price: 920 | 480): Item[] => {
    const rows: [number, number, number?][] = [[460, 0], [285, 1, 460], [900, 1, 460], [245, 2, 285], [405, 2, 285], [560, 2, 900], [1340, 2, 900], [975, 3, 1340], price === 920 ? [920, 4, 975] : [480, 3, 560]];
    const id = (v: number) => (v === price ? "a-me" : `a${v}`);
    return rows.flatMap(([v, d, up]) => [node(id(v), 640 + order.indexOf(v) * 49, 44 + d * 60, v.toLocaleString("vi-VN"), v === price), ...(up ? [link(id(up), id(v))] : [])]);
  };
  // Heap: [mã, tồn] theo vị trí 0 đến 6, 9 và 10.
  const at: Record<number, [number, number]> = { 0: [1458, 48], 1: [1346, 122], 2: [1570, 122], 3: [1270, 196], 4: [1402, 196], 5: [1514, 196], 6: [1626, 196], 9: [1356, 270], 10: [1448, 270] };
  const heap = (rows: Record<number, [string, number]>): Item[] => Object.entries(rows).flatMap(([k, [sku, n]]) => {
    const i = Number(k); const up = rows[(i - 1) >> 1];
    return [node(`m${sku}`, ...at[i], String(n), sku === "10"), ...(i ? [link(`m${up[0]}`, `m${sku}`)] : [])];
  });
  const before = heap({ 0: ["22", 0], 1: ["10", 4], 2: ["06", 6], 3: ["16", 6], 4: ["03", 6], 5: ["13", 10], 6: ["14", 117], 9: ["21", 460], 10: ["09", 11] });
  const after = heap({ 0: ["22", 0], 1: ["03", 6], 2: ["06", 6], 3: ["16", 6], 4: ["09", 11], 5: ["13", 10], 6: ["14", 117], 9: ["21", 460], 10: ["10", 19] });
  const shelf = (on: string[]): Item[] => ([["ph", 270, "Bảng băm: theo mã hàng"], ["pa", 864, "Cây AVL: theo giá bán"], ["pm", 1458, "Min Heap: theo số tồn"]] as const).flatMap(([id, x, label]): Item[] => [
    { k: "zone", id: `z-${id}`, x: x - 270, y: 0, w: 540, h: 330, tone: "soft", z: 0 },
    { k: "box", id, x, y: 342, w: 540, h: 50, d: 0, label, size: 28, tone: on.includes(id) ? "active" : "steel", z: 4 },
    { k: "edge", id: `r-${id}`, a: id, b: "obj", kind: "ref", tone: on.includes(id) ? "active" : "hit", z: 2 },
  ]);
  const obj = (value: string, note: string): Item[] => [
    { k: "box", id: "obj", x: 864, y: 556, w: 430, h: 104, d: 30, label: value, sub: "Loa Bluetooth SF-000010", size: 38, tone: "active", z: 6 },
    { k: "pill", id: "note", x: 1142, y: 556, text: note, tone: "ink", anchor: "start", size: 26, z: 6 },
  ];
  return [
    { lines: [], dur: 4200, say: "Loa Bluetooth chỉ có một đối tượng trong bộ nhớ. Ba cấu trúc cùng trỏ tới nó, mỗi cấu trúc xếp theo một khóa riêng.", items: [...shelf(["ph", "pa", "pm"]), ...hash, ...avl(920), ...before, ...obj("920.000 đ, tồn 4", "một đối tượng")] },
    { lines: [], dur: 4200, say: "Đổi giá thì chỉ cây AVL phải xếp lại. Bảng băm và Min Heap giữ nguyên chỗ.", items: [...shelf(["pa"]), ...hash, ...avl(480), ...before, ...obj("480.000 đ, tồn 4", "giảm giá")] },
    { lines: [], dur: 4200, say: "Nhập hoặc xuất hàng thì chỉ Min Heap phải xếp lại, vì heap xếp theo số tồn.", items: [...shelf(["pm"]), ...hash, ...avl(480), ...after, ...obj("480.000 đ, tồn 19", "nhập 15 chiếc")] },
  ];
}

/** Một lần xuất kho đi qua ba tầng. */
export function framesKienTruc(): Frame[] {
  const W = 1090;
  const base = (on: string[]): Item[] => {
    const t = (id: string): Tone => (on.includes(id) ? "active" : "plain");
    const b = (id: string, x: number, y: number, w: number, h: number, label: string, sub?: string, size = 25): Item => ({ k: "box", id, x, y, w, h, d: 20, label, sub, size, tone: t(id), z: 2 });
    return [
      { k: "slab", id: "f3", x: 20, y: 146, w: W, h: 16, d: 40, tone: "plain" }, { k: "slab", id: "f2", x: 20, y: 498, w: W, h: 16, d: 40, tone: "pine" }, { k: "slab", id: "f1", x: 20, y: 656, w: W, h: 16, d: 40, tone: "plain" },
      { k: "text", id: "l3", x: 24, y: 34, text: "Tầng giao diện: React, TypeScript", size: 24, weight: 700, tone: "ink", anchor: "start" },
      { k: "text", id: "l2", x: 636, y: 218, text: "Tầng xử lý: Java 17, dữ liệu nằm trong RAM", size: 24, weight: 700, tone: "pine", anchor: "start" },
      { k: "text", id: "l1", x: 24, y: 566, text: "Tầng lưu trữ: CSV UTF-8", size: 24, weight: 700, tone: "ink", anchor: "start" },
      b("ui1", 132, 100, 190, 66, "Tổng quan"), b("ui2", 352, 100, 190, 66, "Sản phẩm"), b("ui3", 572, 100, 190, 66, "Nhập, xuất"), b("ui4", 782, 100, 170, 66, "Báo cáo"), b("ui5", 984, 100, 180, 66, "DSA Lab"),
      b("http", 148, 290, 222, 74, "Máy chủ HTTP", "server.java", 24), b("inv", 510, 290, 320, 74, "Bộ điều phối", "khóa đọc, khóa ghi", 24), b("biz", 916, 290, 310, 74, "Nghiệp vụ", "sản phẩm, giao dịch", 24),
      b("hash", 144, 436, 214, 78, "Bảng băm", "mã hàng", 27), b("avl", 414, 436, 214, 78, "Cây AVL", "giá, mã", 27), b("heap", 684, 436, 214, 78, "Min Heap", "tồn, mã", 27), b("stack", 954, 436, 214, 78, "Ngăn xếp", "giao dịch", 27),
      b("c1", 620, 610, 260, 66, "products.csv", undefined, 24), b("c2", 930, 610, 290, 66, "transactions.csv", undefined, 24),
      { k: "edge", id: "a1", a: "http", b: "inv", kind: "next", tone: on.includes("inv") ? "active" : "plain", z: 1 }, { k: "edge", id: "a2", a: "inv", b: "biz", kind: "next", tone: on.includes("biz") ? "active" : "plain", z: 1 },
      { k: "edge", id: "a3", a: "ui3", b: "http", kind: "ref", tone: on.includes("http") ? "active" : "plain", z: 1 },
    ];
  };
  const pk = (x: number, y: number, text: string, tone: "tape" | "pine" = "tape"): Item => ({ k: "pill", id: "pk", x, y, text, tone, size: 24, z: 20 });
  return [
    { lines: [], dur: 2600, say: "Người dùng bấm xuất 6 loa Bluetooth. Giao diện gửi yêu cầu JSON tới máy chủ Java.", items: [...base(["ui3", "http"]), pk(572, 30, "xuất SF-000010, 6 chiếc")] },
    { lines: [], dur: 2600, say: "Bộ điều phối lấy khóa ghi cho cả thao tác. Tra cứu dùng khóa đọc nên nhiều người xem cùng lúc được.", items: [...base(["inv"]), pk(510, 226, "khóa ghi")] },
    { lines: [], dur: 2400, say: "Bảng băm tìm sản phẩm theo mã, trung bình O(1).", items: [...base(["hash"]), pk(144, 374, "SF-000010")] },
    { lines: [], dur: 2800, say: "Nghiệp vụ kiểm tra đủ tồn, trừ số lượng, ghi lịch sử rồi đẩy giao dịch lên ngăn xếp.", items: [...base(["biz", "stack"]), pk(954, 374, "đẩy giao dịch")] },
    { lines: [], dur: 2400, say: "Min Heap sửa vị trí theo số tồn mới. Cây AVL không đổi vì giá không đổi.", items: [...base(["heap"]), pk(684, 374, "tồn mới")] },
    { lines: [], dur: 3000, say: "Ghi cả hai tệp CSV, trả kết quả rồi mới nhả khóa. Nếu ghi lỗi, trả lại số tồn, lịch sử, ngăn xếp và heap.", items: [...base(["c1", "c2"]), pk(770, 548, "ghi tệp rồi trả kết quả", "pine")] },
  ];
}

/** Ghi an toàn hai tệp CSV. */
export function framesCsv(): Frame[] {
  const file = (id: string, x: number, y: number, label: string, sub: string, tone: Tone = "plain"): Item => ({ k: "box", id, x, y, w: 262, h: 84, d: 20, label, sub, size: 25, tone, z: 3, lift: 0 });
  const base = (): Item[] => [
    { k: "zone", id: "z1", x: 20, y: 60, w: 430, h: 390, label: "Đang chuẩn bị", tone: "plain", z: 0 },
    { k: "zone", id: "z2", x: 500, y: 60, w: 440, h: 390, label: "Tệp đang dùng", tone: "soft", z: 0 },
  ];
  const op = file("op", 720, 180, "products.csv", "bản cũ"), ot = file("ot", 720, 340, "transactions.csv", "bản cũ");
  const np = (x: number, t: Tone = "active") => file("np", x, 180, x > 500 ? "products.csv" : "products.next.csv", "bản mới", t);
  const nt = (x: number, t: Tone = "active") => file("nt", x, 340, x > 500 ? "transactions.csv" : "transactions.next.csv", "bản mới", t);
  return [
    { lines: [81, 82], dur: 2400, say: "Giữ bản sao nội dung cũ của tệp sản phẩm để còn đường lui.", items: [...base(), op, ot] },
    { lines: [83, 84, 85], dur: 2800, say: "Ghi xong cả hai bản mới ra tệp riêng. Nếu lỗi ở đây thì tệp đang dùng chưa bị đụng tới.", items: [...base(), op, ot, np(235), nt(235)] },
    { lines: [86, 87], dur: 2400, say: "Thay tệp sản phẩm bằng bản mới.", items: [...base(), ot, np(720), nt(235)] },
    { lines: [88], dur: 2400, say: "Thay tệp giao dịch. Hai tệp lại khớp nhau.", items: [...base(), np(720, "hit"), nt(720, "hit")] },
    { lines: [89, 90, 91, 92, 93], dur: 3400, say: "Nếu lần thay thứ hai lỗi, tệp sản phẩm được khôi phục từ bản sao. Riêng trường hợp mất điện đúng giữa hai lần thay thì chưa bảo đảm.", items: [...base(), file("op", 720, 180, "products.csv", "khôi phục bản cũ", "hit"), ot, nt(235, "bad"), { k: "pill", id: "er", x: 480, y: 505, text: "lỗi khi thay tệp thứ hai", tone: "bad", size: 24 }] },
  ];
}
