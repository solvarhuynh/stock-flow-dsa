import { createFileRoute, Link, useNavigate } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import {
  ArrowLeftRight,
  ArrowRight,
  Boxes,
  CircleSlash,
  Coins,
  Layers,
  PackagePlus,
  TriangleAlert,
  Warehouse,
} from "lucide-react";
import { Badge, Button, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/basic";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { PageHeader } from "@/components/layout/PageHeader";
import {
  StockStatusBadge,
  TransactionStatusBadge,
  TransactionTypeBadge,
} from "@/components/common/badges";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { inventoryApi } from "@/services/api";
import { formatDateTime, formatNumber, formatVnd, formatVndCompact } from "@/lib/format";

export const Route = createFileRoute("/")({
  head: () => ({ meta: [{ title: "Tổng quan — StockFlow" }] }),
  component: DashboardPage,
});

function KpiCard({
  label,
  value,
  hint,
  icon: Icon,
  tooltip,
  badge,
  link,
}: {
  label: string;
  value: string;
  hint: string;
  icon: typeof Boxes;
  tooltip: string;
  badge?: string;
  link?: { to: string; label: string };
}) {
  return (
    <article className="surface-card min-w-0 overflow-hidden p-4">
      <div className="grid grid-cols-[minmax(0,1fr)_auto] items-start gap-2">
        <div className="min-w-0">
          <Tooltip>
            <TooltipTrigger asChild>
              <p className="cursor-help truncate text-xs font-medium text-muted-foreground">{label}</p>
            </TooltipTrigger>
            <TooltipContent>{tooltip}</TooltipContent>
          </Tooltip>
          <p className="mt-2 truncate text-[22px] leading-none font-semibold tracking-[-0.03em] text-slate-950 tnum sm:text-[26px]">
            {value}
          </p>
        </div>
        <span className="grid h-8 w-8 shrink-0 place-items-center rounded-md bg-primary/8 text-primary">
          <Icon className="h-[18px] w-[18px]" strokeWidth={1.75} aria-hidden />
        </span>
      </div>
      <div className="mt-4 flex min-h-5 flex-wrap items-center gap-2 border-t border-border pt-3 text-xs text-muted-foreground">
        <span className="truncate">{hint}</span>
        {badge ? (
          <Badge className="border-destructive/30 bg-destructive/10 text-destructive">{badge}</Badge>
        ) : null}
        {link ? (
          <Link to={link.to} className="ml-auto font-medium text-primary hover:underline">
            {link.label}
          </Link>
        ) : null}
      </div>
    </article>
  );
}

function DashboardPage() {
  const navigate = useNavigate();
  const summary = useQuery({
    queryKey: ["dashboard"],
    queryFn: () => inventoryApi.getDashboard(),
  });

  if (summary.isPending) {
    return (
      <div className="space-y-5">
        <PageHeader title="Tổng quan kho hàng StockFlow" />
        <LoadingBlock rows={6} />
      </div>
    );
  }

  if (summary.isError) {
    return (
      <div className="space-y-5">
        <PageHeader title="Tổng quan kho hàng StockFlow" />
        <ErrorState onRetry={() => summary.refetch()} />
      </div>
    );
  }

  const d = summary.data;

  return (
    <div className="space-y-5">
      <PageHeader
        title="Tổng quan kho hàng StockFlow"
        actions={
          <>
            <Button onClick={() => navigate({ to: "/transactions" })} className="gap-1.5">
              <ArrowLeftRight className="h-4 w-4" aria-hidden />
              Nhập / Xuất kho
            </Button>
            <Button
              variant="outline"
              onClick={() => navigate({ to: "/products" })}
              className="gap-1.5"
            >
              <PackagePlus className="h-4 w-4" aria-hidden />
              Quản lý sản phẩm
            </Button>
          </>
        }
      />

      <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        <KpiCard
          label="Tổng sản phẩm"
          value={formatNumber(d.totalProducts)}
          hint={`Load factor: ${d.dsaHealth.hashLoadFactor}`}
          icon={Boxes}
          tooltip="Tổng số mã SKU đang lưu trong ProductHashTable."
          link={{ to: "/products", label: "Danh mục" }}
        />
        <KpiCard
          label="Tổng tồn kho"
          value={formatNumber(d.totalStock)}
          hint={`Giá trị kho: ${formatVndCompact(d.totalInventoryValue)}`}
          icon={Warehouse}
          tooltip="Tổng số lượng đơn vị hàng tồn và tổng giá trị hàng tồn kho hiện tại."
          link={{ to: "/reports", label: "Chi tiết" }}
        />
        <KpiCard
          label="Sắp hết hàng"
          value={formatNumber(d.lowStockCount)}
          hint="Tồn kho ≤ ngưỡng reorderLevel"
          icon={TriangleAlert}
          tooltip="Sản phẩm còn hàng nhưng đã chạm ngưỡng cần nhập bổ sung."
          badge={d.lowStockCount > 0 ? "Cần chú ý" : undefined}
          link={{ to: "/alerts", label: "Cảnh báo" }}
        />
        <KpiCard
          label="Hết hàng"
          value={formatNumber(d.outOfStockCount)}
          hint={`Min Heap root: ${d.dsaHealth.heapMinSku || "—"} (${d.dsaHealth.heapMinStock})`}
          icon={CircleSlash}
          tooltip="Sản phẩm có tồn kho bằng 0."
          badge={d.outOfStockCount > 0 ? "Ưu tiên nhập" : undefined}
          link={{ to: "/alerts", label: "Xem ngay" }}
        />
        <KpiCard
          label="Doanh thu tích lũy"
          value={formatVndCompact(d.totalRevenue)}
          hint={`Đã xuất ${formatNumber(d.totalOutQuantity)} SP · Nhập ${formatNumber(d.totalInQuantity)} SP`}
          icon={Coins}
          tooltip="Tổng doanh thu từ các giao dịch XUẤT (OUT) ở trạng thái ACTIVE theo giá bán tại thời điểm giao dịch."
          link={{ to: "/reports", label: "Báo cáo" }}
        />
        <KpiCard
          label="Trạng thái 4 cấu trúc DSA"
          value={`AVL h=${d.dsaHealth.avlHeight}`}
          hint={`Hash: ${d.dsaHealth.hashKeys} · Heap: ${d.dsaHealth.heapNodes} · Stack: ${d.dsaHealth.stackSize}`}
          icon={Layers}
          tooltip="Tất cả 4 cấu trúc tự cài đặt bằng Java 17 luôn đồng bộ theo từng thao tác."
          link={{ to: "/visualizer", label: "Trực quan" }}
        />
      </section>

      <div className="grid gap-5 xl:grid-cols-12">
        <section className="surface-card p-5 xl:col-span-5">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold">Top 5 tồn kho thấp nhất (Min Heap)</h2>
              <p className="text-xs text-muted-foreground">
                Lấy trực tiếp từ StockMinHeap — O(k log k), không làm thay đổi heap chính.
              </p>
            </div>
            <Link
              to="/alerts"
              className="inline-flex items-center gap-1 text-xs font-medium text-primary hover:underline"
            >
              Tất cả <ArrowRight className="h-3.5 w-3.5" aria-hidden />
            </Link>
          </div>

          {d.topLowestStock.length === 0 ? (
            <EmptyState title="Kho trống" description="Chưa có sản phẩm trong Min Heap." />
          ) : (
            <div className="mt-4 divide-y divide-border">
              {d.topLowestStock.map((p, idx) => (
                <div key={p.sku} className="flex items-center justify-between gap-3 py-2.5">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs text-muted-foreground">#{idx + 1}</span>
                      <Link
                        to="/products"
                        search={{ sku: p.sku }}
                        className="font-mono text-xs font-semibold text-primary hover:underline"
                      >
                        {p.sku}
                      </Link>
                      <StockStatusBadge status={p.status} />
                    </div>
                    <p className="mt-0.5 truncate text-sm text-slate-800">{p.name}</p>
                  </div>
                  <div className="shrink-0 text-right">
                    <p className="text-sm font-bold text-slate-950 tnum">
                      {formatNumber(p.stock)}
                    </p>
                    <p className="text-[11px] text-muted-foreground tnum">
                      ngưỡng {formatNumber(p.reorderLevel)}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="surface-card p-5 xl:col-span-7">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold">Giao dịch nhập / xuất gần đây</h2>
              <p className="text-xs text-muted-foreground">
                Tổng {formatNumber(d.totalTransactions)} giao dịch · Stack hoàn tác có{" "}
                {formatNumber(d.dsaHealth.stackSize)} mục.
              </p>
            </div>
            <Link
              to="/transactions"
              className="inline-flex items-center gap-1 text-xs font-medium text-primary hover:underline"
            >
              Xem lịch sử <ArrowRight className="h-3.5 w-3.5" aria-hidden />
            </Link>
          </div>

          {d.recentTransactions.length === 0 ? (
            <EmptyState
              title="Chưa có giao dịch"
              description="Thực hiện nhập hoặc xuất hàng để ghi nhận giao dịch."
            />
          ) : (
            <div className="mt-4 overflow-x-auto rounded-md border border-border">
              <Table className="min-w-[600px]">
                <TableHeader>
                  <TableRow>
                    <TableHead>Mã GD</TableHead>
                    <TableHead>SKU</TableHead>
                    <TableHead>Loại</TableHead>
                    <TableHead className="text-right">SL</TableHead>
                    <TableHead className="text-right">Thành tiền</TableHead>
                    <TableHead>Trạng thái</TableHead>
                    <TableHead>Thời gian</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {d.recentTransactions.map((tx) => (
                    <TableRow key={tx.id}>
                      <TableCell className="font-mono text-xs">{tx.id}</TableCell>
                      <TableCell className="font-mono text-xs font-medium">{tx.sku}</TableCell>
                      <TableCell>
                        <TransactionTypeBadge type={tx.type} />
                      </TableCell>
                      <TableCell className="text-right font-semibold tnum">
                        {tx.type === "IN" ? "+" : "-"}
                        {formatNumber(tx.quantity)}
                      </TableCell>
                      <TableCell className="text-right text-xs tnum">
                        {formatVnd(tx.totalAmount)}
                      </TableCell>
                      <TableCell>
                        <TransactionStatusBadge status={tx.status} />
                      </TableCell>
                      <TableCell className="text-xs text-muted-foreground">
                        {formatDateTime(tx.createdAt)}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
