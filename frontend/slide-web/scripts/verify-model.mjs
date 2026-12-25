// Đối chiếu bản mô phỏng trên slide với trạng thái do máy chủ Java trả về (scripts/fixtures/*.json).
import { readFileSync } from "node:fs";
import * as c from "../src/algo/core.ts";
const read = (f) => JSON.parse(readFileSync(new URL(f, import.meta.url), "utf8"));
const fx = (n) => read(`./fixtures/${n}.json`).data;
const ps = read("../src/data/products24.json");
let bad = 0;
const eq = (name, a, b) => { const ok = JSON.stringify(a) === JSON.stringify(b); if (!ok) bad++; console.log(ok ? "ĐẠT " : "SAI ", name, ok ? "" : `\n  slide: ${JSON.stringify(a)}\n  java:  ${JSON.stringify(b)}`); };

// Bảng băm: bảng 4 ô ban đầu, băm lại 11 ô, giá trị băm.
const names = (snap) => snap.buckets.map((b) => (b.entries ?? b.items ?? []).map((e) => e.sku));
let t = c.emptyTable(4); for (const k of ["SF-0Q0Q", "SF-100Q", "SF-LAMP"]) t = c.chainInsert(t, k);
eq("bảng băm 4 ô", t, names(fx("h0").snapshot));
eq("giá trị băm SF-0Q0Q", c.computeHash("SF-0Q0Q").toString(), fx("h1").trace.hashValue);
eq("SF-100Q trùng giá trị băm với SF-0Q0Q", c.computeHash("SF-100Q").toString(), fx("h1").trace.hashValue);
const m2 = c.nextPrime(4 * 2 + 1); let u = c.emptyTable(m2);
for (const chain of t) for (const k of chain) u = c.chainInsert(u, k);
u = c.chainInsert(u, "SF-HUB7");
eq("bảng băm sau khi băm lại", u, names(fx("h2").snapshot));

// AVL: chiều cao, hệ số cân bằng từng nút, phép tìm khoảng.
const root = c.buildAvl(ps); const mine = []; const walk = (n, d) => { if (!n || d > 4) return; mine.push([n.p.sku, d, n.height, c.balance(n)]); walk(n.left, d + 1); walk(n.right, d + 1); }; walk(root, 0);
eq("AVL 24 sản phẩm", mine, fx("avl").nodes.map((n) => [n.sku, n.depth, n.height, n.balanceFactor]));
const r = c.rangeTrace(root, 500000, 950000); const jr = fx("range");
eq("khoảng giá: kết quả", r.found.map((p) => p.sku), jr.items.map((p) => p.sku));
eq("khoảng giá: số nút thăm", r.visited, jr.visitedNodes);

// Min Heap và Top K.
const heap = c.buildHeap(ps);
eq("Min Heap 24 vị trí", heap.map((p) => [p.sku, p.stock]), fx("heap").nodes.map((n) => [n.sku, n.stock]));
eq("Top 3", c.topK(heap, 3).result.map((p) => p.sku), fx("top").items.map((p) => p.sku));
console.log(bad ? `${bad} mục SAI` : "Tất cả khớp với Java.");
process.exit(bad ? 1 : 0);
