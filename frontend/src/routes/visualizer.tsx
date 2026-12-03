import { AlgorithmGuide } from "@/components/common/AlgorithmGuide";
import { createFileRoute } from "@tanstack/react-router";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import type { Transaction } from "@/core/types";
import { Plus, RefreshCw, RotateCcw, Search, Trash2 } from "lucide-react";
import { toast } from "sonner";
import {
  Badge,
  Button,
  Input,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/basic";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PageHeader } from "@/components/layout/PageHeader";
import {
  ComplexityChip,
  StockStatusBadge,
  TransactionTypeBadge,
} from "@/components/common/badges";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { HeapTree } from "@/components/visualizer/HeapTree";
import { alertApi, inventoryApi, transactionApi, visualizerApi } from "@/services/api";
import { formatDateTime, formatMs, formatNumber, formatVnd, formatVndCompact } from "@/lib/format";
import type { AvlNodeView } from "@/core/types";

type VisualizerTab = "hash" | "avl" | "heap" | "stack";

export const Route = createFileRoute("/visualizer")({
  validateSearch: (search: Record<string, unknown>): { tab?: VisualizerTab } => {
    const t = String(search.tab);
    return t === "hash" || t === "avl" || t === "heap" || t === "stack" ? { tab: t } : {};
  },
  head: () => ({ meta: [{ title: "DSA Lab — StockFlow" }] }),
  component: VisualizerPage,
});

/* ------------------------------ Hash Table Tab (M1) ------------------------------ */

function HashTab() {
  const [mode, setMode] = useState<"sandbox" | "live">("sandbox");

  // Read-only live warehouse lookup
  const [liveInput, setLiveInput] = useState("SF-000001");
  const [liveSku, setLiveSku] = useState("SF-000001");

  // Isolated Java Sandbox controls (never mutates real inventory or CSV)
  const [sbSku, setSbSku] = useState("SF-HUB7");
  const [sbName, setSbName] = useState("USB-C Hub 7-Port");
  const [sbPrice, setSbPrice] = useState("680000");
  const [sbQuery, setSbQuery] = useState("SF-0Q0Q");
  const [showRehashDemo, setShowRehashDemo] = useState(false);

  const liveSnap = useQuery({
    queryKey: ["viz-hash-live", liveSku],
    queryFn: () => visualizerApi.getHashSnapshot(24, liveSku),
    enabled: mode === "live",
  });
  const liveLookup = useQuery({
    queryKey: ["viz-hash-live-lookup", liveSku],
    queryFn: () => inventoryApi.lookupProduct(liveSku),
    enabled: mode === "live" && liveSku.length > 0,
  });

  const sandboxInit = useQuery({
    queryKey: ["viz-hash-sandbox"],
    queryFn: () => visualizerApi.runHashSandbox({ op: "snapshot" }),
  });
  const [sandboxState, setSandboxState] = useState<Awaited<
    ReturnType<typeof visualizerApi.runHashSandbox>
  > | null>(null);

  const sandboxAction = useMutation({
    mutationFn: (
      payload: Parameters<typeof visualizerApi.runHashSandbox>[0],
    ) => visualizerApi.runHashSandbox(payload),
    onSuccess: (res) => {
      setSandboxState(res);
      if (res.rehashed) {
        toast.success(res.message);
      } else {
        toast.info(res.message);
      }
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Thao tác Sandbox thất bại."),
  });

  const rehashDemo = useQuery({
    queryKey: ["viz-hash-rehash-demo"],
    queryFn: () => visualizerApi.getHashRehashDemo(),
    enabled: showRehashDemo,
  });

  const activeSandbox = sandboxState ?? sandboxInit.data ?? null;

  return (
    <div className="space-y-4">
      <section className="surface-card p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-base font-semibold">ProductHashTable (M1 · Huỳnh Trung Nghĩa)</h2>
            <p className="text-sm text-muted-foreground">
              Separate Chaining với hàm băm djb2 63-bit và tự động Rehash theo số nguyên tố khi load
              factor &gt; 0.75. Dữ liệu 100% từ Java backend.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <ComplexityChip>Lookup O(1) TB · Worst O(n) · Rehash O(n)</ComplexityChip>
            <Button
              size="sm"
              variant={mode === "sandbox" ? "default" : "outline"}
              onClick={() => setMode("sandbox")}
            >
              Sandbox tương tác (an toàn)
            </Button>
            <Button
              size="sm"
              variant={mode === "live" ? "default" : "outline"}
              onClick={() => setMode("live")}
            >
              Kho thật (10.000 SP · chỉ đọc)
            </Button>
          </div>
        </div>

        {mode === "sandbox" ? (
          <div className="mt-4 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-md border border-primary/20 bg-primary/5 px-3 py-2 text-xs text-slate-700">
              <span>
                <strong>Chế độ Sandbox Java riêng biệt:</strong> Thêm, tìm, xóa và kích hoạt Rehash
                ngay trên <code className="font-mono">ProductHashTable(4, 0.75)</code> trong RAM mà{" "}
                <strong>không làm thay đổi dữ liệu kho thật hay file CSV</strong>.
              </span>
              <div className="flex items-center gap-2">
                <Button
                  size="sm"
                  variant="outline"
                  className="gap-1"
                  onClick={() => setShowRehashDemo((v) => !v)}
                >
                  {showRehashDemo ? "Ẩn so sánh Rehash" : "So sánh trước/sau Rehash"}
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  className="gap-1"
                  disabled={sandboxAction.isPending}
                  onClick={() => sandboxAction.mutate({ op: "reset" })}
                >
                  <RotateCcw className="h-3.5 w-3.5" aria-hidden />
                  Đặt lại Sandbox
                </Button>
              </div>
            </div>

            <div className="grid gap-3 lg:grid-cols-2">
              <form
                className="flex flex-wrap items-center gap-2 rounded-md border border-border bg-muted/20 p-3"
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!sbSku.trim()) {
                    toast.error("Nhập mã SKU cần thêm vào Sandbox.");
                    return;
                  }
                  sandboxAction.mutate({
                    op: "insert",
                    sku: sbSku.trim(),
                    name: sbName.trim() || "Sản phẩm Sandbox",
                    price: Math.max(0, Number(sbPrice || "250000")),
                  });
                }}
              >
                <Input
                  value={sbSku}
                  onChange={(e) => setSbSku(e.target.value)}
                  placeholder="SKU mới (vd: SF-HUB7)"
                  className="w-32 font-mono text-xs"
                />
                <Input
                  value={sbName}
                  onChange={(e) => setSbName(e.target.value)}
                  placeholder="Tên sản phẩm"
                  className="min-w-[130px] flex-1 text-xs"
                />
                <Input
                  type="number"
                  min={0}
                  value={sbPrice}
                  onChange={(e) => setSbPrice(e.target.value)}
                  placeholder="Giá VND"
                  className="w-28 text-xs tnum"
                />
                <Button type="submit" size="sm" className="gap-1" disabled={sandboxAction.isPending}>
                  <Plus className="h-3.5 w-3.5" aria-hidden />
                  Thêm
                </Button>
              </form>

              <form
                className="flex flex-wrap items-center gap-2 rounded-md border border-border bg-muted/20 p-3"
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!sbQuery.trim()) return;
                  sandboxAction.mutate({ op: "search", sku: sbQuery.trim() });
                }}
              >
                <div className="relative min-w-[180px] flex-1">
                  <Search className="absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                  <Input
                    value={sbQuery}
                    onChange={(e) => setSbQuery(e.target.value)}
                    placeholder="Tìm hoặc xóa SKU trong Sandbox…"
                    className="pl-9 font-mono text-xs"
                  />
                </div>
                <Button type="submit" size="sm" disabled={sandboxAction.isPending}>
                  Tìm O(1)
                </Button>
                <Button
                  type="button"
                  size="sm"
                  variant="outline"
                  className="gap-1 text-destructive"
                  disabled={sandboxAction.isPending || !sbQuery.trim()}
                  onClick={() => sandboxAction.mutate({ op: "delete", sku: sbQuery.trim() })}
                >
                  <Trash2 className="h-3.5 w-3.5" aria-hidden />
                  Xóa
                </Button>
              </form>
            </div>

            {activeSandbox?.trace ? (
              <div className="rounded-md border border-primary/25 bg-primary/5 p-3 font-mono text-xs">
                hash("{activeSandbox.trace.input}") = {activeSandbox.trace.hashValue} → bucket [
                <strong>{activeSandbox.trace.bucketIndex}</strong>] · độ dài chuỗi:{" "}
                {activeSandbox.trace.bucketSize} · so sánh: {activeSandbox.trace.comparisons} ·{" "}
                {formatMs(activeSandbox.trace.elapsedMs)} ·{" "}
                <strong>{activeSandbox.trace.found ? "Tìm thấy" : "Không tìm thấy"}</strong>
              </div>
            ) : null}

            {showRehashDemo ? (
              <div className="rounded-md border border-primary/25 bg-slate-50/70 p-4">
                <h3 className="text-sm font-semibold text-primary">
                  So sánh trực tiếp Trước & Sau Rehash (Java ProductHashTable(4, 0.75))
                </h3>
                {rehashDemo.isPending ? (
                  <LoadingBlock rows={2} className="mt-2" />
                ) : rehashDemo.data ? (
                  <>
                    <p className="mt-1 text-sm text-muted-foreground">
                      {rehashDemo.data.explanation}
                    </p>
                    <div className="mt-3 grid gap-4 md:grid-cols-2">
                      {[
                        {
                          title: `Trước Rehash (size=${rehashDemo.data.beforeRehash.size}, cap=${rehashDemo.data.beforeRehash.capacity}, LF=${rehashDemo.data.beforeRehash.loadFactor})`,
                          data: rehashDemo.data.beforeRehash,
                        },
                        {
                          title: `Sau Rehash (size=${rehashDemo.data.afterRehash.size}, cap=${rehashDemo.data.afterRehash.capacity}, LF=${rehashDemo.data.afterRehash.loadFactor})`,
                          data: rehashDemo.data.afterRehash,
                        },
                      ].map((panel) => (
                        <div key={panel.title} className="rounded-md border border-border bg-white p-3">
                          <p className="text-xs font-semibold text-slate-900">{panel.title}</p>
                          <div className="mt-2 space-y-1.5">
                            {panel.data.buckets.map((b) => (
                              <div
                                key={b.index}
                                className={`flex items-center gap-2 rounded border px-2 py-1 font-mono text-[11px] ${
                                  b.collision
                                    ? "border-amber-300 bg-amber-50"
                                    : b.entries.length > 0
                                      ? "border-primary/25 bg-primary/5"
                                      : "border-slate-200 bg-slate-50 text-slate-400"
                                }`}
                              >
                                <span className="w-10 shrink-0 font-semibold">[{b.index}]</span>
                                <span className="truncate">
                                  {b.entries.length === 0
                                    ? "(trống)"
                                    : b.entries.map((e) => e.sku).join(" → ")}
                                </span>
                              </div>
                            ))}
                          </div>
                        </div>
                      ))}
                    </div>
                  </>
                ) : null}
              </div>
            ) : null}

            {sandboxInit.isPending && !activeSandbox ? (
              <LoadingBlock rows={4} />
            ) : activeSandbox ? (
              <HashSnapshotGrid snap={activeSandbox.snapshot} />
            ) : null}
          </div>
        ) : (
          <div className="mt-4 space-y-4">
            <form
              className="flex flex-wrap gap-2"
              onSubmit={(e) => {
                e.preventDefault();
                setLiveSku(liveInput.trim());
              }}
            >
              <div className="relative min-w-[240px] flex-1">
                <Search className="absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  value={liveInput}
                  onChange={(e) => setLiveInput(e.target.value)}
                  placeholder="Nhập mã SKU trong kho thật để kiểm tra bucket (vd: SF-000001)…"
                  className="pl-9 font-mono text-xs"
                />
              </div>
              <Button type="submit" size="sm">
                Kiểm tra Hash O(1)
              </Button>
            </form>

            {liveLookup.data ? (
              <div className="rounded-md border border-primary/25 bg-primary/5 p-3 font-mono text-xs">
                hash("{liveLookup.data.trace.input}") = {liveLookup.data.trace.hashValue} → bucket [
                <strong>{liveLookup.data.trace.bucketIndex}</strong>] (chuỗi:{" "}
                {liveLookup.data.trace.bucketSize}) · so sánh: {liveLookup.data.trace.comparisons} ·{" "}
                {formatMs(liveLookup.data.trace.elapsedMs)} ·{" "}
                <strong>{liveLookup.data.trace.found ? "Tìm thấy" : "Không tìm thấy"}</strong>
              </div>
            ) : null}

            {liveSnap.isPending ? (
              <LoadingBlock rows={4} />
            ) : liveSnap.isError ? (
              <ErrorState onRetry={() => liveSnap.refetch()} />
            ) : (
              <HashSnapshotGrid snap={liveSnap.data} />
            )}
          </div>
        )}
      </section>
    </div>
  );
}

function HashSnapshotGrid({ snap }: { snap: Awaited<ReturnType<typeof visualizerApi.getHashSnapshot>> }) {
  return (
    <div className="space-y-3">
      <dl className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Size / Capacity</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {formatNumber(snap.size)} / {formatNumber(snap.capacity)}
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Load Factor</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {snap.loadFactor} (ngưỡng {snap.loadFactorThreshold})
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Collisions</dt>
          <dd className="mt-1 font-mono text-sm font-bold text-amber-700 tnum">
            {formatNumber(snap.collisionEntries)} mục / {formatNumber(snap.collisionBuckets)} bucket
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Độ dài chuỗi (TB / Max)</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {snap.avgNonEmptyChainLength ?? "—"} / {snap.maxChainLength}
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Số lần Rehash</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {snap.rehashCount}
            {snap.lastRehash
              ? ` (${snap.lastRehash.oldCapacity}→${snap.lastRehash.newCapacity})`
              : ""}
          </dd>
        </div>
      </dl>

      {snap.chainDistribution ? (
        <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
          <span className="font-medium text-slate-700">Phân bố độ dài chuỗi:</span>
          {Object.entries(snap.chainDistribution).map(([len, count]) => (
            <span
              key={len}
              className="rounded border border-border bg-muted/40 px-2 py-0.5 font-mono text-[11px] tnum"
            >
              len={len}: {formatNumber(count)}
            </span>
          ))}
        </div>
      ) : null}

      <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
        {snap.buckets.map((bucket) => {
          const isFocus = bucket.index === snap.focusBucket;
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
                {bucket.entries.length === 0 ? (
                  <p className="font-mono text-[11px] text-slate-400">(trống)</p>
                ) : (
                  bucket.entries.map((e, idx) => (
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
                  ))
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ------------------------------ AVL Tree Tab (M2) ------------------------------ */

const AVL_SVG_W = 920;
const AVL_LEVEL_H = 104;
const AVL_NODE_W = 108;
const AVL_NODE_H = 62;

function avlPos(depth: number, position: number) {
  const slots = 1 << depth;
  const x = ((position + 0.5) / slots) * AVL_SVG_W;
  const y = 44 + depth * AVL_LEVEL_H;
  return { x, y };
}

function AvlTreeDiagram({ nodes }: { nodes: AvlNodeView[] }) {
  if (nodes.length === 0) {
    return (
      <div className="rounded-md border border-dashed border-border p-8 text-center text-sm text-muted-foreground">
        Cây AVL hiện đang trống.
      </div>
    );
  }
  const byId = new Map(nodes.map((n) => [n.id, n]));
  const maxDepth = nodes.reduce((m, n) => Math.max(m, n.depth), 0);
  const svgH = 70 + maxDepth * AVL_LEVEL_H + AVL_NODE_H / 2;

  return (
    <div className="overflow-x-auto rounded-md border border-border bg-white p-3">
      <svg
        viewBox={`0 0 ${AVL_SVG_W} ${svgH}`}
        className="mx-auto block h-auto min-w-[780px] w-full max-w-[960px]"
        role="img"
        aria-label="Sơ đồ cây nhị phân tìm kiếm cân bằng PriceAVLTree"
      >
        {nodes.map((node) => {
          if (!node.parentId) return null;
          const parent = byId.get(node.parentId);
          if (!parent) return null;
          const p = avlPos(parent.depth, parent.position);
          const c = avlPos(node.depth, node.position);
          const midX = (p.x + c.x) / 2;
          const midY = (p.y + AVL_NODE_H / 2 + c.y - AVL_NODE_H / 2) / 2;
          return (
            <g key={`edge-${node.id}`}>
              <line
                x1={p.x}
                y1={p.y + AVL_NODE_H / 2}
                x2={c.x}
                y2={c.y - AVL_NODE_H / 2}
                stroke={node.inRange ? "#087f70" : "#cbd5e1"}
                strokeWidth={node.inRange ? 1.8 : 1.3}
              />
              <text
                x={midX + (node.side === "left" ? -8 : 8)}
                y={midY}
                textAnchor="middle"
                fontSize="9"
                fontWeight="600"
                fill="#64748b"
                fontFamily="IBM Plex Mono, monospace"
              >
                {node.side === "left" ? "L" : "R"}
              </text>
            </g>
          );
        })}

        {nodes.map((node) => {
          const { x, y } = avlPos(node.depth, node.position);
          const shortSku = node.sku.length > 13 ? `${node.sku.slice(0, 12)}…` : node.sku;
          return (
            <g
              key={node.id}
              transform={`translate(${x - AVL_NODE_W / 2}, ${y - AVL_NODE_H / 2})`}
            >
              <title>{`${node.sku} — ${node.name} | Giá: ${formatVnd(node.price)} | h=${node.height}, BF=${node.balanceFactor}`}</title>
              <rect
                width={AVL_NODE_W}
                height={AVL_NODE_H}
                rx={8}
                fill={node.inRange ? "#edf6fb" : "#ffffff"}
                stroke={node.inRange ? "#087f70" : "#cbd5e1"}
                strokeWidth={node.inRange ? 2 : 1.2}
              />
              <text
                x={AVL_NODE_W / 2}
                y={15}
                textAnchor="middle"
                fontSize="9"
                fontWeight="600"
                fill="#64748b"
                fontFamily="IBM Plex Mono, monospace"
              >
                h={node.height} · BF={node.balanceFactor}
              </text>
              <text
                x={AVL_NODE_W / 2}
                y={33}
                textAnchor="middle"
                fontSize="11"
                fontWeight="700"
                fill={node.inRange ? "#087f70" : "#0f172a"}
                fontFamily="Inter, sans-serif"
              >
                {formatVndCompact(node.price)}
              </text>
              <text
                x={AVL_NODE_W / 2}
                y={49}
                textAnchor="middle"
                fontSize="9"
                fill="#475569"
                fontFamily="IBM Plex Mono, monospace"
              >
                {shortSku}
              </text>
            </g>
          );
        })}
      </svg>
    </div>
  );
}

function AvlTab() {
  const [minInput, setMinInput] = useState("500000");
  const [maxInput, setMaxInput] = useState("1500000");
  const [range, setRange] = useState({ min: 500_000, max: 1_500_000 });

  const snap = useQuery({
    queryKey: ["viz-avl", range.min, range.max],
    queryFn: () => visualizerApi.getAvlSnapshot(4, range.min, range.max),
  });

  const rangeRes = useQuery({
    queryKey: ["viz-avl-range", range.min, range.max],
    queryFn: () => inventoryApi.searchByPriceRange(range.min, range.max, 12),
  });

  const applyRange = (e: React.FormEvent) => {
    e.preventDefault();
    const min = Number(minInput);
    const max = Number(maxInput);
    if (!Number.isInteger(min) || !Number.isInteger(max) || min < 0 || max < 0) {
      toast.error("Giá tối thiểu và tối đa phải là số nguyên không âm.");
      return;
    }
    if (min > max) {
      toast.error("Giá tối thiểu không được lớn hơn giá tối đa.");
      return;
    }
    setRange({ min, max });
  };

  if (snap.isPending) return <LoadingBlock rows={5} />;
  if (snap.isError) return <ErrorState onRetry={() => snap.refetch()} />;

  return (
    <section className="surface-card space-y-4 p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-semibold">PriceAVLTree (M2 · Huỳnh Thanh Huy)</h2>
          <p className="text-sm text-muted-foreground">
            Cây nhị phân tìm kiếm tự cân bằng khóa kết hợp (price, SKU). Hiển thị 4 tầng trên cùng
            với liên kết con trái (L) / con phải (R), chiều cao h và hệ số cân bằng BF.
          </p>
        </div>
        <ComplexityChip>Insert/Delete O(log n) · Range O(log n + k)</ComplexityChip>
      </div>

      <form className="flex flex-wrap items-center gap-2" onSubmit={applyRange}>
        <Input
          type="number"
          min={0}
          step={5000}
          value={minInput}
          onChange={(e) => setMinInput(e.target.value)}
          className="w-40 tnum"
          placeholder="Giá min (VND)"
        />
        <span className="text-sm text-muted-foreground">đến</span>
        <Input
          type="number"
          min={0}
          step={5000}
          value={maxInput}
          onChange={(e) => setMaxInput(e.target.value)}
          className="w-40 tnum"
          placeholder="Giá max (VND)"
        />
        <Button type="submit" size="sm">
          Tô sáng & Tìm khoảng giá
        </Button>
      </form>

      <dl className="grid gap-3 sm:grid-cols-4">
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Tổng số nút</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">{formatNumber(snap.data.size)}</dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Chiều cao cây</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            h = {snap.data.height} ({snap.data.isBalanced ? "Cân bằng" : "Lệch"})
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Xoay đơn (LL / RR)</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {formatNumber(snap.data.rotations.LL)} / {formatNumber(snap.data.rotations.RR)}
          </dd>
        </div>
        <div className="rounded-md border border-border p-3">
          <dt className="text-sm text-muted-foreground">Xoay kép (LR / RL)</dt>
          <dd className="mt-1 font-mono text-sm font-bold tnum">
            {formatNumber(snap.data.rotations.LR)} / {formatNumber(snap.data.rotations.RL)}
          </dd>
        </div>
      </dl>

      <AvlTreeDiagram nodes={snap.data.nodes} />

      {rangeRes.data ? (
        <div className="space-y-2 pt-1">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
            <h3 className="font-semibold text-slate-900">
              Kết quả tìm khoảng giá [{formatVnd(range.min)} – {formatVnd(range.max)}] (tăng dần)
            </h3>
            <span className="font-mono text-muted-foreground">
              Khớp {formatNumber(rangeRes.data.totalMatches)} SP · duyệt{" "}
              {formatNumber(rangeRes.data.visitedNodes)}/{formatNumber(rangeRes.data.totalNodes)} nút
              · {formatMs(rangeRes.data.elapsedMs)}
            </span>
          </div>
          {rangeRes.data.items.length === 0 ? (
            <EmptyState
              title="Không có sản phẩm trong khoảng giá này"
              description="Cây AVL đã cắt tỉa các nhánh ngoài khoảng giá."
            />
          ) : (
            <div className="overflow-x-auto rounded-md border border-border">
              <Table className="min-w-[600px]">
                <TableHeader>
                  <TableRow>
                    <TableHead>SKU</TableHead>
                    <TableHead>Tên sản phẩm</TableHead>
                    <TableHead className="text-right">Giá bán</TableHead>
                    <TableHead className="text-right">Tồn kho</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {rangeRes.data.items.map((p) => (
                    <TableRow key={p.sku}>
                      <TableCell className="font-mono text-xs">{p.sku}</TableCell>
                      <TableCell className="text-xs">{p.name}</TableCell>
                      <TableCell className="text-right font-semibold text-primary tnum">
                        {formatVnd(p.price)}
                      </TableCell>
                      <TableCell className="text-right text-xs tnum">{formatNumber(p.stock)}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          )}
        </div>
      ) : null}
    </section>
  );
}

/* ------------------------------ Min Heap Tab (M4) ------------------------------ */

function HeapTab() {
  const [topK, setTopK] = useState("10");

  const snap = useQuery({
    queryKey: ["viz-heap"],
    queryFn: () => visualizerApi.getHeapSnapshot(15),
  });
  const topQuery = useQuery({
    queryKey: ["viz-heap-topk", Number(topK)],
    queryFn: () => alertApi.getTopLowStock(Number(topK)),
  });

  if (snap.isPending) return <LoadingBlock rows={5} />;
  if (snap.isError) return <ErrorState onRetry={() => snap.refetch()} />;

  return (
    <section className="surface-card space-y-5 p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-semibold">StockMinHeap (M4 · Phùng Anh Khôi)</h2>
          <p className="text-sm text-muted-foreground">
            Binary Min Heap sắp theo (tồn kho tăng dần, SKU tăng dần) kèm SkuIndexMap tự cài đặt.
            Tổng: {formatNumber(snap.data.size)} phần tử ({snap.data.isValid ? "Hợp lệ" : "Lỗi"}).
          </p>
        </div>
        <ComplexityChip>Peek O(1) · Update O(log n) · Top K O(k log k)</ComplexityChip>
      </div>

      <HeapTree nodes={snap.data.nodes} />

      <div className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold">Top K sản phẩm tồn kho thấp nhất (không phá hủy Heap)</h3>
            <p className="text-sm text-muted-foreground">
              Gọi <code className="font-mono">StockMinHeap.getTopK(k)</code> bằng heap phụ $O(k \log k)$.
            </p>
          </div>
          <Select value={topK} onValueChange={setTopK}>
            <SelectTrigger className="w-[110px]">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="5">Top 5</SelectItem>
              <SelectItem value="10">Top 10</SelectItem>
              <SelectItem value="20">Top 20</SelectItem>
            </SelectContent>
          </Select>
        </div>

        {topQuery.data ? (
          <div className="overflow-x-auto rounded-md border border-border">
            <Table className="min-w-[600px]">
              <TableHeader>
                <TableRow>
                  <TableHead>#</TableHead>
                  <TableHead>SKU</TableHead>
                  <TableHead>Tên sản phẩm</TableHead>
                  <TableHead className="text-right">Tồn kho</TableHead>
                  <TableHead className="text-right">Ngưỡng</TableHead>
                  <TableHead>Trạng thái</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {topQuery.data.items.map((p, idx) => (
                  <TableRow key={p.sku}>
                    <TableCell className="font-mono text-sm text-muted-foreground">
                      {idx + 1}
                    </TableCell>
                    <TableCell className="font-mono text-xs font-medium">{p.sku}</TableCell>
                    <TableCell className="text-xs">{p.name}</TableCell>
                    <TableCell className="text-right font-bold text-destructive tnum">
                      {formatNumber(p.stock)}
                    </TableCell>
                    <TableCell className="text-right text-sm text-muted-foreground tnum">
                      {formatNumber(p.reorderLevel)}
                    </TableCell>
                    <TableCell>
                      <StockStatusBadge status={p.status} />
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        ) : null}
      </div>
    </section>
  );
}

/* ------------------------------ Undo Stack Tab (M3) ------------------------------ */

function StackTab() {
  const qc = useQueryClient();
  const [confirmUndo, setConfirmUndo] = useState(false);
  const [undoTarget, setUndoTarget] = useState<Transaction | null>(null);

  const snap = useQuery({
    queryKey: ["viz-stack"],
    queryFn: () => visualizerApi.getStackSnapshot(15),
  });

  const undoMutation = useMutation({
    mutationFn: () => transactionApi.undoLatest(undoTarget?.id),
    onSuccess: (res) => {
      toast.success(
        `Pop & hoàn tác ${res.undoneTransaction.id} thành công · Tồn ${res.product.sku}: ${formatNumber(res.product.stock)}.`,
      );
      setConfirmUndo(false);
      void qc.invalidateQueries();
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Hoàn tác thất bại."),
  });

  if (snap.isPending) return <LoadingBlock rows={5} />;
  if (snap.isError) return <ErrorState onRetry={() => snap.refetch()} />;

  return (
    <section className="surface-card space-y-4 p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-semibold">TransactionStack — Undo (M3 · Lê Quang Huy)</h2>
          <p className="text-sm text-muted-foreground">
            Ngăn xếp LIFO danh sách liên kết đơn: <strong>push()</strong> khi nhập/xuất thành công,{" "}
            <strong>peek()</strong> xem đỉnh, <strong>pop()</strong> chỉ khi Undo hợp lệ. Tổng:{" "}
            {formatNumber(snap.data.size)} giao dịch có thể hoàn tác.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <ComplexityChip>Push / Pop / Peek · O(1)</ComplexityChip>
          <Button
            size="sm"
            variant="outline"
            className="gap-1.5"
            disabled={!snap.data.top || undoMutation.isPending}
            onClick={() => { setUndoTarget(snap.data.top); setConfirmUndo(true); }}
          >
            <RotateCcw className="h-3.5 w-3.5" aria-hidden />
            Pop & Undo đỉnh Stack
          </Button>
        </div>
      </div>

      {snap.data.items.length === 0 ? (
        <EmptyState
          title="Stack hoàn tác đang rỗng"
          description="Thực hiện giao dịch Nhập/Xuất tại trang Nhập / Xuất kho để push phần tử mới lên Stack."
        />
      ) : (
        <div className="space-y-2">
          {snap.data.items.map((item) => (
            <div
              key={item.id}
              className={`flex flex-wrap items-center justify-between gap-3 rounded-md border p-3 text-xs ${
                item.isTop ? "border-primary bg-primary/8 ring-1 ring-primary" : "border-border bg-white"
              }`}
            >
              <div className="flex flex-wrap items-center gap-2">
                {item.isTop ? (
                  <Badge className="bg-primary text-white">TOP (PEEK)</Badge>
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

      <AlertDialog open={confirmUndo} onOpenChange={setConfirmUndo}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Xác nhận hoàn tác giao dịch ở đỉnh Stack?</AlertDialogTitle>
            <AlertDialogDescription>
              Thao tác này sẽ hoàn tác giao dịch thật{" "}
              <strong className="font-mono">{undoTarget?.id}</strong> ({undoTarget?.type}{" "}
              {undoTarget?.quantity} × {undoTarget?.sku}), cập nhật lại tồn kho, Min Heap,
              doanh thu và đánh dấu giao dịch là UNDONE.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Hủy</AlertDialogCancel>
            <AlertDialogAction
              onClick={() => undoMutation.mutate()}
              disabled={undoMutation.isPending}
            >
              {undoMutation.isPending ? "Đang hoàn tác…" : "Xác nhận Undo"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </section>
  );
}

function VisualizerPage() {
  const { tab } = Route.useSearch();
  const [current, setCurrent] = useState<VisualizerTab>(tab ?? "hash");

  return (
    <div className="space-y-5">
      <PageHeader
        title="Phòng thực hành thuật toán"
        actions={
          <Button
            size="sm"
            variant="outline"
            className="gap-1.5"
            onClick={() => window.location.reload()}
          >
            <RefreshCw className="h-3.5 w-3.5" aria-hidden />
            Làm mới
          </Button>
        }
      />

      <AlgorithmGuide title="Cách trình bày phần trực quan hóa" steps={["Chọn cấu trúc cần giải thích và chỉ ra khóa, nút hoặc phần tử ở đỉnh.", "Với bảng băm, thao tác trong vùng thử nghiệm để quan sát va chạm và mở rộng bảng.", "Đối chiếu kết quả với dữ liệu Java trả về; kho thật là vùng xem riêng."]} complexity="Các cấu trúc và số liệu được lấy từ backend Java. Thao tác Undo ở tab Stack tác động đến kho thật." />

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
