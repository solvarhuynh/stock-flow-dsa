import { createFileRoute, Link } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import {
  ArrowUpRight,
  Boxes,
  Package,
  PackagePlus,
  TriangleAlert,
  Wallet,
} from "lucide-react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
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
  const stockStates = [
    { name: "Còn hàng", value: healthy, color: "var(--success)" },
    { name: "Sắp hết", value: d.lowStockCount, color: "var(--warning)" },
    { name: "Hết hàng", value: d.outOfStockCount, color: "var(--destructive)" },
  ];
  const metrics = [
    { label: "Sản phẩm", value: formatNumber(d.totalProducts), to: "/products", icon: Package, tone: "bg-success/10 text-success" },
    { label: "Tồn kho", value: formatNumber(d.totalStock), to: "/products", icon: Boxes, tone: "bg-primary/10 text-primary" },
    { label: "Cần nhập", value: formatNumber(d.lowStockCount + d.outOfStockCount), to: "/alerts", icon: TriangleAlert, tone: "bg-warning/10 text-warning", alert: d.lowStockCount + d.outOfStockCount > 0 },
    { label: "Doanh thu", value: formatVndCompact(d.totalRevenue), to: "/reports", icon: Wallet, tone: "bg-plum-soft text-plum" },
  ];
  const dailySeries = revenue.data?.series.slice(-14) ?? [];
  const maxRevenue = Math.max(1, ...dailySeries.map((item) => item.revenue));

  return (
    <div className="space-y-5">
      <PageHeader
        title="Tổng quan kho hàng"
        actions={
          <Link to="/transactions" className={buttonVariants()}>
            <PackagePlus className="size-4" aria-hidden /> Tạo phiếu nhập / xuất
          </Link>
        }
      />

      <section className="grid grid-cols-2 gap-4 xl:grid-cols-4" aria-label="Số liệu tổng quan">
        {metrics.map((metric) => (
          <Link
            key={metric.label}
            to={metric.to}
            className="surface-card group p-4 transition-transform hover:-translate-y-0.5 sm:p-5"
          >
            <div className="flex items-start justify-between">
              <span className={`grid size-10 place-items-center rounded-2xl ${metric.tone}`}>
                <metric.icon className="size-5" strokeWidth={1.8} aria-hidden />
              </span>
              <ArrowUpRight className="size-4 text-muted-foreground opacity-0 transition-opacity group-hover:opacity-100" aria-hidden />
            </div>
            <p className="mt-4 text-xs font-medium text-muted-foreground">{metric.label}</p>
            <p className={`mt-1 text-2xl font-semibold tracking-tight tnum sm:text-[28px] ${metric.alert ? "text-warning" : ""}`}>
              {metric.value}
            </p>
          </Link>
        ))}
      </section>

      <div className="grid gap-4 xl:grid-cols-12">
        <section className="surface-card min-w-0 p-5 xl:col-span-8">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-base font-semibold">Doanh thu theo ngày</h2>
            <Link to="/reports" className="text-[13px] font-semibold text-primary hover:underline">Xem báo cáo</Link>
          </div>
          {revenue.isPending ? <LoadingBlock className="mt-6" rows={4} /> : revenue.isError ? <ErrorState onRetry={() => revenue.refetch()} /> : dailySeries.length === 0 ? <EmptyState title="Chưa có doanh thu" description="Tạo phiếu xuất hàng để bắt đầu theo dõi." /> : (
            <div className="mt-5 h-64 min-w-0" role="img" aria-label="Biểu đồ cột doanh thu theo ngày, số liệu chi tiết tại trang Báo cáo">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={dailySeries} margin={{ left: 0, right: 8, top: 8, bottom: 0 }}>
                  <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="3 3" />
                  <XAxis dataKey="period" axisLine={false} tickLine={false} tick={{ fontSize: 11, fill: "var(--muted-foreground)" }} tickFormatter={(value: string) => value.slice(5)} minTickGap={24} dy={8} />
                  <YAxis width={56} axisLine={false} tickLine={false} tick={{ fontSize: 11, fill: "var(--muted-foreground)" }} tickFormatter={(value) => formatVndCompact(Number(value))} />
                  <Tooltip cursor={{ fill: "var(--muted)", opacity: 0.45 }} formatter={(value) => [formatVnd(Number(value)), "Doanh thu"]} contentStyle={{ borderRadius: 14, borderColor: "var(--border)", background: "var(--card)" }} />
                  <Bar dataKey="revenue" radius={[8, 8, 2, 2]} maxBarSize={34} isAnimationActive={false}>
                    {dailySeries.map((item) => (
                      <Cell
                        key={item.period}
                        fill="var(--primary)"
                        fillOpacity={item.revenue === maxRevenue ? 1 : 0.22}
                      />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </section>

        <section className="surface-card p-5 xl:col-span-4">
          <h2 className="text-base font-semibold">Tình trạng kho</h2>
          <div className="relative mx-auto mt-3 h-48 w-full max-w-[260px]" role="img" aria-label="Tỷ lệ sản phẩm còn hàng, sắp hết và hết hàng">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={stockStates} dataKey="value" nameKey="name" innerRadius="64%" outerRadius="92%" paddingAngle={3} cornerRadius={8} stroke="none" isAnimationActive={false}>
                  {stockStates.map((state) => <Cell key={state.name} fill={state.color} />)}
                </Pie>
                <Tooltip formatter={(value) => [formatNumber(Number(value)), "Sản phẩm"]} contentStyle={{ borderRadius: 14, borderColor: "var(--border)", background: "var(--card)" }} />
              </PieChart>
            </ResponsiveContainer>
            <div className="pointer-events-none absolute inset-0 grid place-content-center text-center">
              <p className="text-2xl font-semibold tracking-tight tnum">{formatNumber(d.totalProducts)}</p>
              <p className="text-[11px] text-muted-foreground">sản phẩm</p>
            </div>
          </div>
          <dl className="mt-2 space-y-2.5">
            {stockStates.map((state) => (
              <div key={state.name} className="flex items-center gap-2 text-[13px]">
                <span className="size-2.5 rounded-full" style={{ background: state.color }} aria-hidden />
                <dt className="text-muted-foreground">{state.name}</dt>
                <dd className="ml-auto font-semibold tnum">{formatNumber(state.value)}</dd>
              </div>
            ))}
          </dl>
          <div className="mt-4 flex items-center justify-between rounded-2xl bg-muted/60 px-3.5 py-3">
            <span className="text-[13px] text-muted-foreground">Giá trị tồn</span>
            <strong className="text-sm font-semibold tnum">{formatVndCompact(d.totalInventoryValue)}</strong>
          </div>
        </section>
      </div>

      <div className="grid gap-4 xl:grid-cols-12">
        <section className="surface-card min-w-0 overflow-hidden xl:col-span-7">
          <div className="flex flex-wrap items-center justify-between gap-3 p-5 pb-3">
            <h2 className="text-base font-semibold">Tồn kho thấp nhất</h2>
            <Link to="/alerts" className="text-[13px] font-semibold text-primary hover:underline">Xem cảnh báo</Link>
          </div>
          {d.topLowestStock.length === 0 ? <EmptyState title="Kho đang trống" description="Thêm sản phẩm để theo dõi tồn kho." /> : (
            <div className="px-2 pb-2">
              <Table className="table-fixed sm:min-w-[520px] sm:table-auto">
                <TableHeader><TableRow><TableHead className="w-2/3 sm:w-auto">Sản phẩm</TableHead><TableHead className="text-right">Tồn</TableHead><TableHead className="hidden text-right sm:table-cell">Ngưỡng</TableHead><TableHead className="hidden sm:table-cell">Trạng thái</TableHead></TableRow></TableHeader>
                <TableBody>{d.topLowestStock.map((product) => (
                  <TableRow key={product.sku}>
                    <TableCell><Link to="/products" search={{ sku: product.sku }} className="break-words font-medium hover:text-primary hover:underline focus-visible:outline-2 focus-visible:outline-ring">{product.name}</Link><p className="mt-0.5 text-[11px] text-muted-foreground">{product.sku}</p><div className="mt-2 sm:hidden"><StockStatusBadge status={product.status} /></div></TableCell>
                    <TableCell className="text-right font-semibold tnum">{formatNumber(product.stock)}</TableCell>
                    <TableCell className="hidden text-right text-muted-foreground tnum sm:table-cell">{formatNumber(product.reorderLevel)}</TableCell>
                    <TableCell className="hidden sm:table-cell"><StockStatusBadge status={product.status} /></TableCell>
                  </TableRow>
                ))}</TableBody>
              </Table>
            </div>
          )}
        </section>

        <section className="surface-card min-w-0 overflow-hidden xl:col-span-5">
          <div className="flex flex-wrap items-center justify-between gap-3 p-5 pb-3">
            <h2 className="text-base font-semibold">Hoạt động gần đây</h2>
            <Link to="/transactions" className="text-[13px] font-semibold text-primary hover:underline">Xem lịch sử</Link>
          </div>
          {d.recentTransactions.length === 0 ? <EmptyState title="Chưa có giao dịch" description="Tạo phiếu nhập hoặc xuất để ghi nhận hoạt động." /> : (
            <div className="px-2 pb-2">
              <Table className="table-fixed">
                <TableHeader><TableRow><TableHead className="w-[52%]">Giao dịch</TableHead><TableHead className="w-12 text-right">SL</TableHead><TableHead className="text-right">Thành tiền</TableHead></TableRow></TableHeader>
                <TableBody>
                  {d.recentTransactions.slice(0, 5).map((tx) => (
                    <TableRow key={tx.id}>
                      <TableCell>
                        <p className="break-words font-medium">{tx.productName}</p>
                        <p className="mt-0.5 text-[11px] text-muted-foreground">{tx.id} · {formatDateTime(tx.createdAt)}</p>
                        <div className="mt-1.5 flex flex-wrap gap-1.5">
                          <TransactionTypeBadge type={tx.type} />
                          {tx.status === "UNDONE" ? <TransactionStatusBadge status={tx.status} /> : null}
                        </div>
                      </TableCell>
                      <TableCell className="text-right font-semibold tnum">{tx.type === "IN" ? "+" : "−"}{formatNumber(tx.quantity)}</TableCell>
                      <TableCell className="text-right tnum">{formatVnd(tx.totalAmount)}</TableCell>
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
