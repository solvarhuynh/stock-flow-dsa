import type { BenchmarkOperation, StockStatus, TransactionStatus, TransactionType } from "@/core/types";

const nf = new Intl.NumberFormat("vi-VN");

export function formatNumber(value: number): string {
  return nf.format(value);
}

export function formatVnd(value: number): string {
  return `${nf.format(value)} ₫`;
}

export function formatVndCompact(value: number): string {
  const abs = Math.abs(value);
  if (abs >= 1_000_000_000) return `${nf.format(Number((value / 1_000_000_000).toFixed(2)))} tỷ ₫`;
  if (abs >= 1_000_000) return `${nf.format(Number((value / 1_000_000).toFixed(1)))} tr ₫`;
  if (abs >= 1_000) return `${nf.format(Math.round(value / 1_000))} nghìn ₫`;
  return `${nf.format(value)} ₫`;
}

export function formatMs(value: number): string {
  if (value < 0.01) return `${(value * 1000).toFixed(2)} µs`;
  return `${value.toFixed(value < 1 ? 3 : 2)} ms`;
}

export function formatDateTime(iso: string): string {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  });
}

export const statusLabel: Record<StockStatus, string> = {
  in_stock: "Còn hàng",
  low_stock: "Sắp hết",
  out_of_stock: "Hết hàng",
};

export const txTypeLabel: Record<TransactionType, string> = {
  IN: "Nhập kho",
  OUT: "Xuất kho",
};

export const txStatusLabel: Record<TransactionStatus, string> = {
  ACTIVE: "Hiệu lực",
  UNDONE: "Đã hoàn tác",
};

export const operationLabel: Record<BenchmarkOperation, string> = {
  hash_lookup: "Tra cứu SKU bằng Hash Table",
  avl_range: "Tìm khoảng giá bằng cây AVL",
  heap_peek: "Xem tồn kho thấp nhất (Min Heap)",
  heap_topk: "Top K tồn kho thấp nhất (Min Heap)",
};

export const benchmarkInfo: Record<
  BenchmarkOperation,
  { dsa: string; baseline: string; description: string }
> = {
  hash_lookup: {
    dsa: "ProductHashTable — O(1) TB",
    baseline: "Linear Search — O(n)",
    description: "Tra cứu sản phẩm chính xác theo mã SKU.",
  },
  avl_range: {
    dsa: "PriceAVLTree — O(log n + k)",
    baseline: "Duyệt toàn bộ + Merge Sort — O(n + k log k)",
    description: "Tìm danh sách sản phẩm trong khoảng giá tăng dần.",
  },
  heap_peek: {
    dsa: "StockMinHeap.peek() — O(1)",
    baseline: "Duyệt toàn bộ danh sách — O(n)",
    description: "Lấy sản phẩm có mức tồn kho thấp nhất.",
  },
  heap_topk: {
    dsa: "StockMinHeap.getTopK(10) — O(k log k)",
    baseline: "Merge Sort toàn bộ danh sách — O(n log n)",
    description: "Lấy Top 10 sản phẩm tồn kho thấp nhất mà không làm thay đổi heap.",
  },
};
