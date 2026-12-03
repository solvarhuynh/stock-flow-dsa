import { createFileRoute, Link } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { PackagePlus } from "lucide-react";
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { PageHeader } from "@/components/layout/PageHeader";
import { StockStatusBadge, TransactionStatusBadge, TransactionTypeBadge } from "@/components/common/badges";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { AlgorithmGuide } from "@/components/common/AlgorithmGuide";
import { buttonVariants, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/basic";
import { inventoryApi, reportApi } from "@/services/api";
import { formatDateTime, formatNumber, formatVnd, formatVndCompact } from "@/lib/format";

export const Route = createFileRoute("/")({
  head: () => ({ meta: [{ title: "Tổng quan — StockFlow" }] }),
  component: DashboardPage,
});

function DashboardPage() {
  const summary = useQuery({ queryKey: ["dashboard"], queryFn: inventoryApi.getDashboard });
  const revenue = useQuery({ queryKey: ["revenue", "daily"], queryFn: reportApi.getDailyRevenue });

  if (summary.isPending) return <div className="space-y-6"><PageHeader title="Tổng quan kho hàng" /><LoadingBlock rows={6} /></div>;
  if (summary.isError) return <div className="space-y-6"><PageHeader title="Tổng quan kho hàng" /><ErrorState onRetry={() => summary.refetch()} /></div>;

  const d = summary.data;
  const healthy = Math.max(0, d.totalProducts - d.lowStockCount - d.outOfStockCount);
  const states = [
    { label: "Còn hàng", count: healthy, color: "var(--success)" },
    { label: "Sắp hết hàng", count: d.lowStockCount, color: "var(--warning)" },
    { label: "Hết hàng", count: d.outOfStockCount, color: "var(--destructive)" },
  ];
  const metrics = [
    { label: "Sản phẩm", value: formatNumber(d.totalProducts), hint: "Mã sản phẩm trong kho", to: "/products" },
    { label: "Số lượng tồn", value: formatNumber(d.totalStock), hint: "Tổng đơn vị hàng hóa", to: "/products" },
    { label: "Cần nhập bổ sung", value: formatNumber(d.lowStockCount + d.outOfStockCount), hint: "Sắp hết hoặc đã hết hàng", to: "/alerts" },
    { label: "Doanh thu tích lũy", value: formatVndCompact(d.totalRevenue), hint: "Phiếu xuất còn hiệu lực", to: "/reports" },
  ];

  return (
    <div className="space-y-6">
      <PageHeader title="Tổng quan kho hàng" actions={
        <Link to="/transactions" className={buttonVariants()}>
          <PackagePlus className="size-4" aria-hidden /> Tạo phiếu nhập / xuất
        </Link>
      } />

      <section className="surface-card grid grid-cols-2 overflow-hidden xl:grid-cols-4" aria-label="Số liệu tổng quan">
        {metrics.map((metric, index) => (
          <Link key={metric.label} to={metric.to} className={`p-4 transition-colors hover:bg-muted/40 focus-visible:outline-2 focus-visible:outline-ring sm:p-5 ${index % 2 ? "border-l" : ""} ${index > 1 ? "border-t xl:border-t-0 xl:border-l" : ""}`}>
            <p className="text-sm text-muted-foreground">{metric.label}</p>
            <p className={`mt-2 text-2xl font-semibold leading-tight tracking-tight tnum sm:text-[30px] ${metric.to === "/alerts" && d.lowStockCount + d.outOfStockCount > 0 ? "text-warning" : "text-foreground"}`}>{metric.value}</p>
            <p className="mt-1 text-xs text-muted-foreground">{metric.hint}</p>
          </Link>
        ))}
      </section>

      <div className="grid gap-5 xl:grid-cols-12">
        <section className="surface-card min-w-0 overflow-hidden xl:col-span-8">
          <div className="flex flex-wrap items-center justify-between gap-3 p-5">
            <div><h2 className="text-lg font-semibold">Tồn kho thấp nhất</h2><p className="mt-1 text-sm text-muted-foreground">Đối chiếu số lượng còn lại với ngưỡng cần nhập.</p></div>
            <Link to="/alerts" className={buttonVariants({ variant: "outline", size: "sm" })}>Xem cảnh báo</Link>
          </div>
          {d.topLowestStock.length === 0 ? <EmptyState title="Kho đang trống" description="Thêm sản phẩm để theo dõi tồn kho." /> : (
            <div className="px-1 pb-1">
              <Table className="table-fixed sm:min-w-[560px] sm:table-auto">
                <TableHeader><TableRow><TableHead className="w-2/3 sm:w-auto">Sản phẩm</TableHead><TableHead className="text-right">Tồn kho</TableHead><TableHead className="hidden text-right sm:table-cell">Ngưỡng nhập</TableHead><TableHead className="hidden sm:table-cell">Trạng thái</TableHead></TableRow></TableHeader>
                <TableBody>{d.topLowestStock.map((product) => (
                  <TableRow key={product.sku}>
                    <TableCell><Link to="/products" search={{ sku: product.sku }} className="break-words font-semibold hover:text-primary hover:underline focus-visible:outline-2 focus-visible:outline-ring">{product.name}</Link><p className="mt-1 text-xs text-muted-foreground">{product.sku}</p><div className="mt-2 sm:hidden"><StockStatusBadge status={product.status} /></div></TableCell>
                    <TableCell className="text-right font-semibold tnum">{formatNumber(product.stock)}</TableCell>
                    <TableCell className="hidden text-right text-muted-foreground tnum sm:table-cell">{formatNumber(product.reorderLevel)}</TableCell>
                    <TableCell className="hidden sm:table-cell"><StockStatusBadge status={product.status} /></TableCell>
                  </TableRow>
                ))}</TableBody>
              </Table>
            </div>
          )}
        </section>

        <section className="surface-card p-5 xl:col-span-4">
          <h2 className="text-lg font-semibold">Tình trạng kho</h2>
          <p className="mt-4 text-sm text-muted-foreground">Giá trị hàng tồn</p>
          <p className="mt-1 text-[28px] font-semibold tracking-tight tnum">{formatVndCompact(d.totalInventoryValue)}</p>
          <div className="mt-5 flex h-2 gap-0.5 overflow-hidden rounded-full bg-muted" aria-hidden>
            {states.map((state) => <span key={state.label} style={{ background: state.color, width: `${d.totalProducts ? state.count / d.totalProducts * 100 : 0}%` }} />)}
          </div>
          <dl className="mt-4 space-y-3">
            {states.map((state) => (
              <div key={state.label} className="flex items-center gap-2 text-sm">
                <span className="size-2.5 rounded-full" style={{ background: state.color }} aria-hidden />
                <dt className="text-muted-foreground">{state.label}</dt>
                <dd className="ml-auto font-semibold tnum">{formatNumber(state.count)}</dd>
              </div>
            ))}
          </dl>
          <div className="mt-5 space-y-2 border-t pt-4 text-sm text-muted-foreground">
            <p className="flex justify-between gap-3">Đã nhập <strong className="font-semibold text-foreground tnum">{formatNumber(d.totalInQuantity)}</strong></p>
            <p className="flex justify-between gap-3">Đã xuất <strong className="font-semibold text-foreground tnum">{formatNumber(d.totalOutQuantity)}</strong></p>
          </div>
        </section>
      </div>

      <div className="grid gap-5 xl:grid-cols-12">
        <section className="surface-card min-w-0 p-5 xl:col-span-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div><h2 className="text-lg font-semibold">Doanh thu theo ngày</h2><p className="mt-1 text-sm text-muted-foreground">24 kỳ gần nhất có giao dịch</p></div>
            <Link to="/reports" className="text-sm font-semibold text-primary hover:underline">Xem báo cáo</Link>
          </div>
          {revenue.isPending ? <LoadingBlock className="mt-6" rows={4} /> : revenue.isError ? <ErrorState onRetry={() => revenue.refetch()} /> : revenue.data.series.length === 0 ? <EmptyState title="Chưa có doanh thu" description="Tạo phiếu xuất hàng để bắt đầu theo dõi." /> : (
            <div className="mt-6 h-64 min-w-0" role="img" aria-label="Biểu đồ doanh thu theo ngày, số liệu chi tiết tại trang Báo cáo">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={revenue.data.series.slice(-24)} margin={{ left: 0, right: 8, top: 5, bottom: 0 }}>
                  <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="3 3" />
                  <XAxis dataKey="period" axisLine={false} tickLine={false} tick={{ fontSize: 11, fill: "var(--muted-foreground)" }} tickFormatter={(value: string) => value.slice(5)} minTickGap={30} dy={8} />
                  <YAxis width={60} axisLine={false} tickLine={false} tick={{ fontSize: 11, fill: "var(--muted-foreground)" }} tickFormatter={(value) => formatVndCompact(Number(value))} />
                  <Tooltip formatter={(value) => [formatVnd(Number(value)), "Doanh thu"]} contentStyle={{ borderRadius: 8, borderColor: "var(--border)" }} />
                  <Area type="monotone" dataKey="revenue" stroke="var(--primary)" strokeWidth={2} fill="var(--accent)" isAnimationActive={false} />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </section>

        <section className="surface-card min-w-0 overflow-hidden xl:col-span-7">
          <div className="flex flex-wrap items-center justify-between gap-3 p-5">
            <h2 className="text-lg font-semibold">Hoạt động gần đây</h2>
            <Link to="/transactions" className="text-sm font-semibold text-primary hover:underline">Xem lịch sử</Link>
          </div>
          {d.recentTransactions.length === 0 ? <EmptyState title="Chưa có giao dịch" description="Tạo phiếu nhập hoặc xuất để ghi nhận hoạt động." /> : (
            <div className="px-1 pb-1">
              <Table className="table-fixed sm:min-w-[510px] sm:table-auto">
                <TableHeader><TableRow><TableHead className="w-3/5 sm:w-auto">Giao dịch / Sản phẩm</TableHead><TableHead className="hidden sm:table-cell">Loại</TableHead><TableHead className="text-right">Số lượng</TableHead><TableHead className="hidden text-right sm:table-cell">Thành tiền</TableHead></TableRow></TableHeader>
                <TableBody>
                  {d.recentTransactions.slice(0, 5).map((tx) => (
                    <TableRow key={tx.id}>
                      <TableCell><p className="max-w-60 break-words font-medium sm:truncate">{tx.productName}</p><p className="mt-1 text-xs text-muted-foreground">{tx.id} · {formatDateTime(tx.createdAt)}</p><div className="mt-2 sm:hidden"><TransactionTypeBadge type={tx.type} /></div>{tx.status === "UNDONE" ? <div className="mt-1"><TransactionStatusBadge status={tx.status} /></div> : null}</TableCell>
                      <TableCell className="hidden sm:table-cell"><TransactionTypeBadge type={tx.type} /></TableCell>
                      <TableCell className="text-right font-semibold tnum">{tx.type === "IN" ? "+" : "−"}{formatNumber(tx.quantity)}<p className="mt-1 text-xs font-normal text-muted-foreground sm:hidden">{formatVnd(tx.totalAmount)}</p></TableCell>
                      <TableCell className="hidden text-right tnum sm:table-cell">{formatVnd(tx.totalAmount)}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          )}
        </section>
      </div>

      <AlgorithmGuide title="Giải thích kiến trúc khi bảo vệ đồ án" steps={[
        "Hash Table quản lý sản phẩm theo SKU. AVL sắp xếp cùng sản phẩm theo giá.",
        "Min Heap tìm sản phẩm tồn thấp nhất. Stack ghi thứ tự hoàn tác giao dịch.",
        "Java xử lý nghiệp vụ, lưu CSV và trả kết quả cho giao diện React.",
      ]} complexity={`Hash có ${formatNumber(d.dsaHealth.hashKeys)} khóa · AVL cao ${d.dsaHealth.avlHeight} · Heap có ${formatNumber(d.dsaHealth.heapNodes)} nút · Stack có ${formatNumber(d.dsaHealth.stackSize)} giao dịch.`} />
    </div>
  );
}
