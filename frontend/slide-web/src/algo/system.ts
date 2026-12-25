import type { Frame, Item, Tone } from "./types";

/** Đổi giá: một sản phẩm nằm trong ba chỉ mục. */
export function framesDoiGia(): Frame[] {
  type S = { v: number; id?: string; l?: S; r?: S };
  const T = (v: number, l?: S, r?: S, id?: string): S => ({ v, l, r, id });
  const order = [245, 285, 405, 460, 480, 560, 900, 920, 1340];
  const L = () => T(285, T(245), T(405));
  const full = T(460, L(), T(900, T(560), T(1340, T(920, undefined, undefined, "me"))));
  const gone = T(460, L(), T(900, T(560), T(1340)));
  const done = T(460, L(), T(900, T(560, T(480, undefined, undefined, "me")), T(1340)));
  const draw = (t: S, tone: Record<number, Tone> = {}): Item[] => {
    const out: Item[] = [];
    const go = (n: S | undefined, d: number, p?: string) => {
      if (!n) return; const id = n.id ?? `n${n.v}`;
      out.push({ k: "box", id, x: 384 + order.indexOf(n.v) * 66, y: 90 + d * 112, w: 66, h: 48, d: 13, label: n.v.toLocaleString("vi-VN"), size: 23, tone: tone[n.v] ?? (n.id ? "active" : "plain"), z: n.id ? 5 : 2 });
      if (p) out.push({ k: "edge", id: `e${id}`, a: p, b: id, kind: "tree", tone: "plain", z: 1 });
      go(n.l, d + 1, id); go(n.r, d + 1, id);
    };
    go(t, 0); return out;
  };
  const obj = (price: string, tone: Tone = "active"): Item[] => [
    { k: "box", id: "obj", x: 165, y: 120, w: 270, h: 132, d: 30, label: price, sub: "SF-000010, tồn 4", size: 42, tone, z: 3 },
    { k: "text", id: "ot", x: 30, y: 24, text: "Một đối tượng sản phẩm", size: 23, weight: 700, tone: "ink", anchor: "start" },
  ];
  const idx = (avl: "plain" | "active" | "bad"): Item[] => [
    { k: "slab", id: "ih", x: 30, y: 262, w: 270, h: 56, d: 12, label: "Bảng băm: mã", labelSize: 22, tone: "plain" },
    { k: "slab", id: "ia", x: 30, y: 350, w: 270, h: 56, d: 12, label: "Cây AVL: giá, mã", labelSize: 22, tone: avl },
    { k: "slab", id: "im", x: 30, y: 438, w: 270, h: 56, d: 12, label: "Min Heap: tồn, mã", labelSize: 22, tone: "plain" },
  ];
  return [
    { lines: [63, 64, 65], dur: 3000, say: "Loa Bluetooth SF-000010 giá 920 nghìn. Ba chỉ mục cùng trỏ tới một đối tượng, không có bản sao. Cần giảm giá còn 480 nghìn.", items: [...obj("920.000 đ"), ...idx("plain"), ...draw(full)] },
    { lines: [68, 69, 70], dur: 2800, say: "Bước 1: xóa nút khỏi cây AVL theo giá cũ, khi giá trong cây và giá dùng để tìm còn khớp nhau.", items: [...obj("920.000 đ"), ...idx("active"), ...draw(gone, { 1340: "steel" })] },
    { lines: [72, 73, 74, 75, 76], dur: 2400, say: "Bước 2: đổi giá trên đối tượng. Bảng băm và Min Heap thấy ngay giá mới vì dùng chung tham chiếu.", items: [...obj("480.000 đ"), ...idx("plain"), ...draw(gone)] },
    { lines: [77, 78], dur: 2800, say: "Bước 3: chèn lại theo giá mới. Từ 460 sang phải, từ 900 sang trái, từ 560 sang trái.", items: [...obj("480.000 đ"), ...idx("active"), ...draw(done, { 460: "steel", 900: "steel", 560: "steel" }).map((i) => (i.id === "me" ? { ...i, from: [165, 120] as [number, number], lift: 40 } as Item : i))] },
    { lines: [69, 70], dur: 3600, say: "Nếu tìm nút cũ bằng giá mới 480 thì rẽ sang 560 và không gặp. Nút 920 kẹt lại trong cây, tìm khoảng giá sẽ trả kết quả sai.", items: [...obj("480.000 đ", "bad"), ...idx("bad"), ...draw(full, { 460: "steel", 900: "steel", 560: "steel", 920: "bad" }), { k: "pill", id: "miss", x: 648, y: 412, text: "480 không có ở nhánh này", tone: "bad", size: 22 }] },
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
    { lines: [], dur: 3000, say: "Ghi cả hai tệp CSV, trả kết quả rồi mới nhả khóa. Nếu ghi lỗi, bộ nhớ trở về trạng thái cũ.", items: [...base(["c1", "c2"]), pk(770, 548, "ghi tệp rồi trả kết quả", "pine")] },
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
