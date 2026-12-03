import { createFileRoute } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Search } from "lucide-react";
import { Badge, Button, Input } from "@/components/ui/basic";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PageHeader } from "@/components/layout/PageHeader";
import {
  ComplexityChip,
  TransactionTypeBadge,
} from "@/components/common/badges";
import { ErrorState, LoadingBlock } from "@/components/common/states";
import { HeapTree } from "@/components/visualizer/HeapTree";
import { inventoryApi, visualizerApi } from "@/services/api";
import { formatDateTime, formatMs, formatNumber, formatVnd } from "@/lib/format";
import type { AvlNodeView } from "@/core/types";

type VisualizerTab = "hash" | "avl" | "heap" | "stack";

export const Route = createFileRoute("/visualizer")({
  validateSearch: (search: Record<string, unknown>): { tab?: VisualizerTab } => {
    const t = String(search.tab);
    return t === "hash" || t === "avl" || t === "heap" || t === "stack" ? { tab: t } : {};
  },
  head: () => ({ meta: [{ title: "Trực quan DSA — StockFlow" }] }),
  component: VisualizerPage,
});

function HashTab() {
  const [input, setInput] = useState("PRD-CMCX-R837344");
  const [sku, setSku] = useState("PRD-CMCX-R837344");

  const snap = useQuery({
    queryKey: ["viz-hash", sku],
    queryFn: () => visualizerApi.getHashSnapshot(24, sku),
  });
  const lookup = useQuery({
    queryKey: ["viz-hash-lookup", sku],
    queryFn: () => inventoryApi.lookupProduct(sku),
    enabled: sku.length > 0,
  });

  return (
    <div className="space-y-4">
      <section className="surface-card p-5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-semibold">ProductHashTable (M1 · Huỳnh Trung Nghĩa)</h2>
            <p className="text-xs text-muted-foreground">
              Separate Chaining với hàm băm djb2 63-bit và tự động Rehash khi load factor &gt; 0.75.
            </p>
          </div>
          <ComplexityChip>Lookup O(1) TB · Rehash O(n)</ComplexityChip>
        </div>

        <form
          className="mt-4 flex flex-wrap gap-2"
          onSubmit={(e) => {
            e.preventDefault();
            setSku(input.trim());
          }}
        >
          <div className="relative min-w-[240px] flex-1">
            <Search className="absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Nhập SKU cần kiểm tra bucket…"
              className="pl-9 font-mono"
            />
          </div>
          <Button type="submit">Kiểm tra Hash</Button>
        </form>

        {lookup.data ? (
          <div className="mt-3 rounded-md border border-primary/25 bg-primary/5 p-3 font-mono text-xs">
            hash("{lookup.data.trace.input}") = {lookup.data.trace.hashValue} → bucket [
            <strong>{lookup.data.trace.bucketIndex}</strong>] · so sánh:{" "}
            {lookup.data.trace.comparisons} · {formatMs(lookup.data.trace.elapsedMs)} ·{" "}
            {lookup.data.trace.found ? "Tìm thấy" : "Không tìm thấy"}
          </div>
        ) : null}

        {snap.isPending ? (
          <LoadingBlock rows={4} className="mt-4" />
        ) : snap.isError ? (
          <ErrorState onRetry={() => snap.refetch()} />
        ) : (
          <>
            <dl className="mt-4 grid gap-3 sm:grid-cols-4">
              <div className="rounded-md border border-border p-3">
                <dt className="text-xs text-muted-foreground">Số khóa / Dung lượng</dt>
                <dd className="mt-1 font-mono text-sm font-bold tnum">
                  {formatNumber(snap.data.size)} / {formatNumber(snap.data.capacity)}
                </dd>
              </div>
              <div className="rounded-md border border-border p-3">
                <dt className="text-xs text-muted-foreground">Load Factor</dt>
                <dd className="mt-1 font-mono text-sm font-bold tnum">{snap.data.loadFactor}</dd>
              </div>
              <div className="rounded-md border border-border p-3">
                <dt className="text-xs text-muted-foreground">Bucket có va chạm</dt>
                <dd className="mt-1 font-mono text-sm font-bold text-amber-700 tnum">
                  {formatNumber(snap.data.collisionBuckets)} (max chain: {snap.data.maxChainLength})
                </dd>
              </div>
              <div className="rounded-md border border-border p-3">
                <dt className="text-xs text-muted-foreground">Số lần Rehash</dt>
                <dd className="mt-1 font-mono text-sm font-bold tnum">{snap.data.rehashCount}</dd>
              </div>
            </dl>

            <div className="mt-4 grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
              {snap.data.buckets.map((bucket) => {
                const isFocus = bucket.index === snap.data.focusBucket;
                return (
                  <div
                    key={bucket.index}
                    className={`rounded-md border p-3 text-xs ${
                      isFocus
                        ? "border-primary bg-primary/8 ring-1 ring-primary"
                        : bucket.collision
                          ? "border-amber-300 bg-amber-50/60"
                          : "border-border bg-white"
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-mono font-semibold">Bucket [{bucket.index}]</span>
                      {bucket.collision ? (
                        <Badge className="border-amber-300 bg-amber-100 text-amber-800">
                          Collision ({bucket.entries.length})
                        </Badge>
                      ) : (
                        <span className="text-muted-foreground">{bucket.entries.length} mục</span>
                      )}
                    </div>
                    <div className="mt-2 space-y-1">
                      {bucket.entries.map((e, idx) => (
                        <div
                          key={e.sku}
                          className="flex items-center justify-between gap-2 rounded bg-white/80 px-2 py-1 font-mono text-[11px]"
                        >
                          <span className="truncate font-medium">
                            {idx > 0 ? "→ " : ""}
                            {e.sku}
                          </span>
                          <span className="shrink-0 text-muted-foreground tnum">
                            {formatVnd(e.price)}
                          </span>
                        </div>
                      ))}
                    </div>
                  </div>
                );
              })}
            </div>
          </>
        )}
      </section>
    </div>
  );
}

function AvlTab() {
  const [minP, setMinP] = useState("500000");
  const [maxP, setMaxP] = useState("2500000");

  const snap = useQuery({
    queryKey: ["viz-avl", minP, maxP],
    queryFn: () => visualizerApi.getAvlSnapshot(4, Number(minP) || 0, Number(maxP) || 10_000_000),
  });

  if (snap.isPending) return <LoadingBlock rows={5} />;
  if (snap.isError) return <ErrorState onRetry={() => snap.refetch()} />;

  const byDepth: Record<number, AvlNodeView[]> = {};
  for (const n of snap.data.nodes) {
    byDepth[n.depth] = byDepth[n.depth] ?? [];
    byDepth[n.depth].push(n);
  }
  const depths = Object.keys(byDepth)
    .map(Number)
    .sort((a, b) => a - b);

  return (
    <section className="surface-card space-y-4 p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-semibold">PriceAVLTree (M2 · Huỳnh Thanh Huy)</h2>
          <p className="text-xs text-muted-foreground">
            Cây nhị phân tìm kiếm tự cân bằng khóa (price, SKU). Hiển thị {snap.data.maxDepthShown}{" "}
            tầng trên cùng cùng hệ số cân bằng (BF) và thống kê phép xoay LL/RR/LR/RL.
          </p>
        </div>
        <ComplexityChip>Insert/Delete O(log n) · Range O(log n + k)</ComplexityChip>
      </div>

      <div className="flex flex-wrap items-center gap-3">
        <Input
          type="number"
          value={minP}
          onChange={(e) => setMinP(e.target.value)}
          className="w-40 tnum"
          placeholder="Giá min"
        />
        <span className="text-xs text-muted-foreground">đến</span>
        <Input
          type="number"
          value={maxP}
          onChange={(e) => setMaxP(e.target.value)}
          className="w-40 tnum"
          placeholder="Giá max"
        />
        <span className="text-xs text-muted-foreground">
          (Nút nằm trong khoảng giá sẽ được tô xanh)
        </span>
      </div>

      <dl className="grid gap-3 sm:grid-cols-4">
        <div className="rounded-md border border-border p-3">
          <dt className="text-xs text-muted-foreground">Tổng số nút</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">{formatNumber(snap.data.size)}</dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-xs text-muted-foreground">Chiều cao cây</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            h = {snap.data.height} ({snap.data.isBalanced ? "Cân bằng" : "Lệch"})
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-xs text-muted-foreground">Xoay đơn (LL / RR)</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {formatNumber(snap.data.rotations.LL)} / {formatNumber(snap.data.rotations.RR)}
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-xs text-muted-foreground">Xoay kép (LR / RL)</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {formatNumber(snap.data.rotations.LR)} / {formatNumber(snap.data.rotations.RL)}
          </dd>
        </div>
      </dl>

      <div className="overflow-x-auto rounded-md border border-border bg-white p-4">
        <div className="min-w-[700px] space-y-5">
          {depths.map((d) => (
            <div key={d} className="flex items-start justify-center gap-2.5">
              {byDepth[d].map((node) => (
                <div
                  key={node.id}
                  className={`min-w-[120px] max-w-[155px] rounded-md border px-2.5 py-2 text-center text-xs ${
                    node.inRange
                      ? "border-primary bg-primary/12 ring-1 ring-primary"
                      : "border-border bg-slate-50/70"
                  }`}
                >
                  <p className="text-[10px] text-muted-foreground">
                    {node.side === "root" ? "ROOT" : node.side.toUpperCase()} · h={node.height} ·
                    BF={node.balanceFactor}
                  </p>
                  <p className="mt-0.5 font-semibold text-primary tnum">{formatVnd(node.price)}</p>
                  <p className="truncate font-mono text-[10px] text-slate-600" title={node.sku}>
                    {node.sku}
                  </p>
                </div>
              ))}
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}

function HeapTab() {
  const snap = useQuery({
    queryKey: ["viz-heap"],
    queryFn: () => visualizerApi.getHeapSnapshot(15),
  });

  if (snap.isPending) return <LoadingBlock rows={5} />;
  if (snap.isError) return <ErrorState onRetry={() => snap.refetch()} />;

  return (
    <section className="surface-card space-y-4 p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-semibold">StockMinHeap (M4 · Phùng Anh Khôi)</h2>
          <p className="text-xs text-muted-foreground">
            Binary Min Heap sắp theo (stock tăng dần, SKU tăng dần) kèm SkuIndexMap tự cài đặt để
            update/remove đạt O(log n). Tổng: {formatNumber(snap.data.size)} phần tử (
            {snap.data.isValid ? "Hợp lệ" : "Lỗi"}).
          </p>
        </div>
        <ComplexityChip>Peek O(1) · Update O(log n) · Top K O(k log k)</ComplexityChip>
      </div>

      <HeapTree nodes={snap.data.nodes} />
    </section>
  );
}

function StackTab() {
  const snap = useQuery({
    queryKey: ["viz-stack"],
    queryFn: () => visualizerApi.getStackSnapshot(15),
  });

  if (snap.isPending) return <LoadingBlock rows={5} />;
  if (snap.isError) return <ErrorState onRetry={() => snap.refetch()} />;

  return (
    <section className="surface-card space-y-4 p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-semibold">TransactionStack — Undo (M3 · Lê Quang Huy)</h2>
          <p className="text-xs text-muted-foreground">
            Cấu trúc Stack LIFO danh sách liên kết đơn. Đỉnh Stack (TOP) là giao dịch gần nhất sẽ
            được hoàn tác tiếp theo. Tổng số phần tử: {formatNumber(snap.data.size)}.
          </p>
        </div>
        <ComplexityChip>Push / Pop / Peek · O(1)</ComplexityChip>
      </div>

      {snap.data.items.length === 0 ? (
        <p className="text-sm text-muted-foreground">Stack hoàn tác hiện đang rỗng.</p>
      ) : (
        <div className="space-y-2">
          {snap.data.items.map((item) => (
            <div
              key={item.id}
              className={`flex flex-wrap items-center justify-between gap-3 rounded-md border p-3 text-xs ${
                item.isTop ? "border-primary bg-primary/8 ring-1 ring-primary" : "border-border bg-white"
              }`}
            >
              <div className="flex items-center gap-2">
                {item.isTop ? (
                  <Badge className="bg-primary text-white">TOP</Badge>
                ) : (
                  <span className="font-mono text-muted-foreground">#{item.stackPosition}</span>
                )}
                <span className="font-mono font-semibold">{item.id}</span>
                <TransactionTypeBadge type={item.type} />
                <span className="font-mono text-slate-700">{item.sku}</span>
                <span className="text-muted-foreground">— {item.productName}</span>
              </div>
              <div className="flex items-center gap-3 tnum">
                <span>
                  SL: <strong>{item.quantity}</strong> ({item.stockBefore} → {item.stockAfter})
                </span>
                <span className="font-medium text-primary">{formatVnd(item.totalAmount)}</span>
                <span className="text-muted-foreground">{formatDateTime(item.createdAt)}</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}

function VisualizerPage() {
  const { tab } = Route.useSearch();
  const [current, setCurrent] = useState<VisualizerTab>(tab ?? "hash");

  return (
    <div className="space-y-5">
      <PageHeader title="Trực quan 4 cấu trúc dữ liệu (DSA Visualizer)" />

      <Tabs value={current} onValueChange={(v) => setCurrent(v as VisualizerTab)} className="space-y-4">
        <TabsList>
          <TabsTrigger value="hash">Hash Table (M1)</TabsTrigger>
          <TabsTrigger value="avl">AVL Tree (M2)</TabsTrigger>
          <TabsTrigger value="heap">Min Heap (M4)</TabsTrigger>
          <TabsTrigger value="stack">Undo Stack (M3)</TabsTrigger>
        </TabsList>

        <TabsContent value="hash">
          <HashTab />
        </TabsContent>
        <TabsContent value="avl">
          <AvlTab />
        </TabsContent>
        <TabsContent value="heap">
          <HeapTab />
        </TabsContent>
        <TabsContent value="stack">
          <StackTab />
        </TabsContent>
      </Tabs>
    </div>
  );
}
