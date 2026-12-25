// Bản mô phỏng tối giản của bốn cấu trúc, viết theo đúng thứ tự xử lý trong mã Java của nhóm.
// scripts/verify-model.mjs đối chiếu kết quả ở đây với trạng thái lấy từ máy chủ Java thật.
export interface Product { sku: string; name: string; price: number; stock: number; reorder: number }

// ---- Bảng băm: hash.java ----
const MASK64 = (1n << 64n) - 1n;
const MASK63 = 0x7fffffffffffffffn;

export function computeHash(key: string): bigint {
  let h = 5381n;
  for (const ch of key) h = (((h << 5n) + h) + BigInt(ch.charCodeAt(0))) & MASK64;
  return h & MASK63;
}
export const bucketOf = (key: string, m: number): number => Number(computeHash(key) % BigInt(m));

export function nextPrime(target: number): number {
  let c = Math.max(5, target % 2 === 0 ? target + 1 : target);
  const prime = (n: number) => { for (let d = 3; d * d <= n; d += 2) if (n % d === 0) return false; return n % 2 === 1; };
  while (!prime(c)) c += 2;
  return c;
}
/** Chèn đầu chuỗi như `buckets[idx] = new Entry(key, product, buckets[idx])`. */
export function chainInsert(table: string[][], key: string): string[][] {
  const i = bucketOf(key, table.length);
  return table.map((c, j) => (j === i ? [key, ...c] : c));
}
export const emptyTable = (m: number): string[][] => Array.from({ length: m }, () => []);

// ---- Cây AVL: avl.java, khóa ghép (giá, SKU) ----
export interface Node { p: Product; left: Node | null; right: Node | null; height: number }
const H = (n: Node | null) => (n ? n.height : 0);
const cmpKey = (a: Product, b: Product) => a.price - b.price || (a.sku < b.sku ? -1 : a.sku > b.sku ? 1 : 0);
const upd = (n: Node) => { n.height = 1 + Math.max(H(n.left), H(n.right)); };
export const balance = (n: Node | null) => (n ? H(n.left) - H(n.right) : 0);
function rotR(y: Node): Node { const x = y.left!; const mid = x.right; x.right = y; y.left = mid; upd(y); upd(x); return x; }
function rotL(x: Node): Node { const y = x.right!; const mid = y.left; y.left = x; x.right = mid; upd(x); upd(y); return y; }
function rebalance(n: Node): Node {
  upd(n);
  const b = balance(n);
  if (b > 1) { if (balance(n.left) < 0) n.left = rotL(n.left!); return rotR(n); }
  if (b < -1) { if (balance(n.right) > 0) n.right = rotR(n.right!); return rotL(n); }
  return n;
}
export function avlInsert(n: Node | null, p: Product): Node {
  if (!n) return { p, left: null, right: null, height: 1 };
  const c = cmpKey(p, n.p);
  if (c < 0) n.left = avlInsert(n.left, p); else if (c > 0) n.right = avlInsert(n.right, p); else { n.p = p; return n; }
  return rebalance(n);
}
export const buildAvl = (ps: Product[]) => ps.reduce<Node | null>((r, p) => avlInsert(r, p), null)!;

export interface RangeEvent { node: Node; added: boolean; skipLeft: boolean; skipRight: boolean; lines: number[] }
/** Mô phỏng collectRange: mỗi sự kiện ứng với lúc thăm nút hoặc lúc thêm nút vào kết quả. */
export function rangeTrace(root: Node, min: number, max: number): { events: RangeEvent[]; visited: number; found: Product[] } {
  const events: RangeEvent[] = []; const found: Product[] = []; let visited = 0;
  const go = (n: Node | null) => {
    if (!n) return;
    visited++;
    const p = n.p.price; const inside = p >= min && p <= max;
    const direct = p < min || !n.left; // không phải đi trái trước khi xét chính nút này
    events.push({ node: n, added: direct && inside, skipLeft: p < min, skipRight: p > max,
      lines: [213, ...(p < min ? [214] : [214, 215]), ...(direct && inside ? [217, 218] : []), ...(p > max ? [220] : [])] });
    if (p >= min) go(n.left);
    if (inside) {
      found.push(n.p);
      if (!direct) events.push({ node: n, added: true, skipLeft: false, skipRight: false, lines: [217, 218, 219] });
    }
    if (p <= max) go(n.right);
  };
  go(root);
  return { events, visited, found };
}

// ---- Min Heap: heap.java, khóa ghép (tồn, SKU) ----
export const cmpStock = (a: Product, b: Product) => a.stock - b.stock || (a.sku < b.sku ? -1 : a.sku > b.sku ? 1 : 0);
export function siftUp<T>(a: T[], i: number, cmp: (x: T, y: T) => number, onSwap?: (i: number, j: number) => void) {
  while (i > 0) {
    const parent = (i - 1) >> 1;
    if (cmp(a[i], a[parent]) >= 0) return;
    [a[i], a[parent]] = [a[parent], a[i]]; onSwap?.(i, parent); i = parent;
  }
}
export function siftDown<T>(a: T[], i: number, cmp: (x: T, y: T) => number, onSwap?: (i: number, j: number) => void) {
  for (;;) {
    const l = 2 * i + 1, r = 2 * i + 2; let s = i;
    if (l < a.length && cmp(a[l], a[s]) < 0) s = l;
    if (r < a.length && cmp(a[r], a[s]) < 0) s = r;
    if (s === i) return;
    [a[i], a[s]] = [a[s], a[i]]; onSwap?.(i, s); i = s;
  }
}
export function buildHeap(ps: Product[]): Product[] {
  const h: Product[] = [];
  for (const p of ps) { h.push(p); siftUp(h, h.length - 1, cmpStock); }
  return h;
}
export interface TopStep { before: number[]; best: number; afterTake: number[]; pushed: number[]; after: number[] }
/** alerts.getTopLowestStock: heap phụ chứa chỉ số ứng viên, heap chính giữ nguyên. */
export function topK(heap: Product[], k: number): { steps: TopStep[]; result: Product[] } {
  const cmp = (x: number, y: number) => cmpStock(heap[x], heap[y]);
  const aux = [0]; const steps: TopStep[] = []; const result: Product[] = [];
  while (aux.length && result.length < k) {
    const before = [...aux]; const best = aux[0]; const last = aux.pop()!;
    if (aux.length) { aux[0] = last; siftDown(aux, 0, cmp); }
    const afterTake = [...aux]; result.push(heap[best]);
    const pushed: number[] = [];
    for (const c of [2 * best + 1, 2 * best + 2]) if (c < heap.length) { aux.push(c); siftUp(aux, aux.length - 1, cmp); pushed.push(c); }
    steps.push({ before, best, afterTake, pushed, after: [...aux] });
  }
  return { steps, result };
}
