import { AlgorithmGuide } from "@/components/common/AlgorithmGuide";
import { createFileRoute } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/basic";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PageHeader } from "@/components/layout/PageHeader";
import { ComplexityChip, StockStatusBadge } from "@/components/common/badges";
import { Pagination } from "@/components/common/Pagination";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { alertApi } from "@/services/api";
import { formatNumber, formatVnd } from "@/lib/format";
import type { Product } from "@/core/types";

export const Route = createFileRoute("/alerts")({
  head: () => ({ meta: [{ title: "Cảnh báo tồn kho — StockFlow" }] }),
  component: AlertsPage,
});

function ProductAlertTable({ items }: { items: Product[] }) {
  const [page, setPage] = useState(1);
  const pageSize = 20;
  const pageCount = Math.max(1, Math.ceil(items.length / pageSize));
  const safePage = Math.min(page, pageCount);
  const slice = items.slice((safePage - 1) * pageSize, safePage * pageSize);

  if (items.length === 0) {
    return (
      <EmptyState
        title="Không có sản phẩm nào trong nhóm này"
        description="Mức tồn kho hiện tại đều an toàn."
      />
    );
  }
  return (
    <>
      <div className="mt-4 overflow-x-auto rounded-md border border-border">
        <Table className="min-w-[700px]">
          <TableHeader>
            <TableRow>
              <TableHead>SKU</TableHead>
              <TableHead>Tên sản phẩm</TableHead>
              <TableHead>Danh mục</TableHead>
              <TableHead className="text-right">Tồn kho</TableHead>
              <TableHead className="text-right">Ngưỡng cảnh báo</TableHead>
              <TableHead className="text-right">Giá bán</TableHead>
              <TableHead>Trạng thái</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {slice.map((p) => (
              <TableRow key={p.sku}>
                <TableCell className="font-mono text-xs font-medium">{p.sku}</TableCell>
                <TableCell className="text-sm">{p.name}</TableCell>
                <TableCell className="text-sm text-muted-foreground">{p.category}</TableCell>
                <TableCell className="text-right font-bold text-destructive tnum">
                  {formatNumber(p.stock)}
                </TableCell>
                <TableCell className="text-right text-sm text-muted-foreground tnum">
                  {formatNumber(p.reorderLevel)}
                </TableCell>
                <TableCell className="text-right text-xs tnum">{formatVnd(p.price)}</TableCell>
                <TableCell>
                  <StockStatusBadge status={p.status} />
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
      {items.length > pageSize ? (
        <div className="mt-3">
          <Pagination
            from={(safePage - 1) * pageSize + 1}
            to={Math.min(safePage * pageSize, items.length)}
            total={items.length}
            unit="sản phẩm"
            page={safePage}
            pageCount={pageCount}
            onPrev={() => setPage((p) => Math.max(1, p - 1))}
            onNext={() => setPage((p) => Math.min(pageCount, p + 1))}
          />
        </div>
      ) : null}
    </>
  );
}

function AlertsPage() {
  const [topK, setTopK] = useState("10");

  const alertsQuery = useQuery({
    queryKey: ["low-stock-alerts"],
    queryFn: () => alertApi.getLowStockAlerts(),
  });

  const topKQuery = useQuery({
    queryKey: ["top-low-stock", Number(topK)],
    queryFn: () => alertApi.getTopLowStock(Number(topK)),
  });

  return (
    <div className="space-y-5">
      <PageHeader title="Cảnh báo tồn kho" />

      {alertsQuery.data ? (
        <div className="grid gap-4 sm:grid-cols-3">
          <div className="surface-card p-4">
            <p className="text-sm text-muted-foreground">Hết hàng (stock = 0)</p>
            <p className="mt-1 text-2xl font-bold text-destructive tnum">
              {formatNumber(alertsQuery.data.outOfStockCount)}
            </p>
          </div>
          <div className="surface-card p-4">
            <p className="text-sm text-muted-foreground">Sắp hết (0 &lt; stock ≤ reorderLevel)</p>
            <p className="mt-1 text-2xl font-bold text-amber-700 tnum">
              {formatNumber(alertsQuery.data.lowStockCount)}
            </p>
          </div>
          <div className="surface-card p-4">
            <p className="text-sm text-muted-foreground">Tổng sản phẩm trong StockMinHeap</p>
            <p className="mt-1 text-2xl font-bold text-slate-950 tnum">
              {formatNumber(topKQuery.data?.heapSize ?? 0)}
            </p>
          </div>
        </div>
      ) : null}

      <AlgorithmGuide title="Phân biệt Top K và cảnh báo theo ngưỡng" steps={["Min Heap giữ sản phẩm có tồn kho thấp nhất ở gốc.", "Top K lấy k sản phẩm có tồn kho thấp nhất, không thay đổi Heap chính.", "Cảnh báo xét ngưỡng riêng của từng sản phẩm; hết hàng khi tồn bằng 0."]} complexity="Peek O(1) · Top K O(k log k) · Lọc cảnh báo theo ngưỡng O(n)." />

      <Tabs defaultValue="topk" className="space-y-4">
        <TabsList>
          <TabsTrigger value="topk">Top K tồn kho thấp nhất (Min Heap)</TabsTrigger>
          <TabsTrigger value="out">
            Hết hàng ({alertsQuery.data?.outOfStockCount ?? 0})
          </TabsTrigger>
          <TabsTrigger value="low">
            Chạm ngưỡng cảnh báo ({alertsQuery.data?.lowStockCount ?? 0})
          </TabsTrigger>
        </TabsList>

        <TabsContent value="topk">
          <section className="surface-card p-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold">Top K sản phẩm có tồn kho thấp nhất</h2>
                <p className="text-sm text-muted-foreground">
                  Lấy theo thứ tự (tồn kho tăng dần, SKU tăng dần) từ StockMinHeap mà không làm mất
                  dữ liệu heap chính. Lưu ý: danh sách này khác với danh sách chạm ngưỡng
                  reorderLevel riêng của từng sản phẩm.
                </p>
              </div>
              <div className="flex items-center gap-2">
                <ComplexityChip>O(k log k) non-destructive</ComplexityChip>
                <Select value={topK} onValueChange={setTopK}>
                  <SelectTrigger className="w-[110px]">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="5">Top 5</SelectItem>
                    <SelectItem value="10">Top 10</SelectItem>
                    <SelectItem value="20">Top 20</SelectItem>
                    <SelectItem value="50">Top 50</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>

            {topKQuery.isPending ? (
              <LoadingBlock rows={5} className="mt-4" />
            ) : topKQuery.isError ? (
              <div className="mt-4">
                <ErrorState onRetry={() => topKQuery.refetch()} />
              </div>
            ) : (
              <ProductAlertTable items={topKQuery.data.items} />
            )}
          </section>
        </TabsContent>

        <TabsContent value="out">
          <section className="surface-card p-5">
            <h2 className="text-base font-semibold">Danh sách sản phẩm hết hàng (stock = 0)</h2>
            {alertsQuery.isPending ? (
              <LoadingBlock rows={5} className="mt-4" />
            ) : alertsQuery.isError ? (
              <ErrorState onRetry={() => alertsQuery.refetch()} />
            ) : (
              <ProductAlertTable items={alertsQuery.data.outOfStock} />
            )}
          </section>
        </TabsContent>

        <TabsContent value="low">
          <section className="surface-card p-5">
            <h2 className="text-base font-semibold">
              Sản phẩm chạm ngưỡng cảnh báo riêng (0 &lt; stock ≤ reorderLevel)
            </h2>
            {alertsQuery.isPending ? (
              <LoadingBlock rows={5} className="mt-4" />
            ) : alertsQuery.isError ? (
              <ErrorState onRetry={() => alertsQuery.refetch()} />
            ) : (
              <ProductAlertTable items={alertsQuery.data.lowStock} />
            )}
          </section>
        </TabsContent>
      </Tabs>
    </div>
  );
}
