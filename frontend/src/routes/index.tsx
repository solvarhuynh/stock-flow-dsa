import { createFileRoute, Link } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { ArrowDownLeft, ArrowRight, ArrowUpRight, Boxes, Coins, PackagePlus, TriangleAlert, Warehouse } from "lucide-react";
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { PageHeader } from "@/components/layout/PageHeader";
import { StockStatusBadge, TransactionTypeBadge } from "@/components/common/badges";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { AlgorithmGuide } from "@/components/common/AlgorithmGuide";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/basic";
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
    { label: "Còn hàng", count: healthy, color: "#087f70" },
    { label: "Sắp hết hàng", count: d.lowStockCount, color: "#d59a3d" },
    { label: "Hết hàng", count: d.outOfStockCount, color: "#c64046" },
  ];
  const metrics = [
    { label: "Sản phẩm trong kho", value: formatNumber(d.totalProducts), hint: "Mã sản phẩm đang quản lý", icon: Boxes, to: "/products" },
    { label: "Tổng số lượng tồn", value: formatNumber(d.totalStock), hint: "Đơn vị hàng hóa", icon: Warehouse, to: "/products" },
    { label: "Cần nhập bổ sung", value: formatNumber(d.lowStockCount + d.outOfStockCount), hint: "Sắp hết hoặc đã hết hàng", icon: TriangleAlert, to: "/alerts" },
    { label: "Doanh thu tích lũy", value: formatVndCompact(d.totalRevenue), hint: "Từ phiếu xuất có hiệu lực", icon: Coins, to: "/reports" },
  ];

  return (
    <div className="space-y-6">
      <PageHeader title="Tổng quan kho hàng" actions={
        <Link to="/transactions" className="inline-flex min-h-10 items-center justify-center gap-2 rounded-md bg-primary px-4 text-sm font-semibold text-white hover:bg-primary/90">
          <PackagePlus className="size-4" aria-hidden /> Tạo phiếu nhập / xuất
        </Link>
      } />

      <section className="grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4" aria-label="Số liệu tổng quan">
        {metrics.map((metric) => (
          <Link key={metric.label} to={metric.to} className="surface-card group p-4 sm:p-5 transition-colors hover:border-primary/40 focus-visible:outline-2 focus-visible:outline-ring">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs sm:text-sm text-muted-foreground">{metric.label}</span>
              <metric.icon className="size-5 text-primary" strokeWidth={1.7} aria-hidden />
            </div>
            <p className="mt-3 text-2xl sm:text-[32px] leading-tight font-semibold tracking-tight text-[#173b47] tnum">{metric.value}</p>
            <p className="mt-2 text-xs text-muted-foreground">{metric.hint}</p>
          </Link>
        ))}
      </section>

      <div className="grid gap-5 xl:grid-cols-12">
        <section className="surface-card p-5 sm:p-6 xl:col-span-8">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 className="text-lg font-semibold">Doanh thu theo ngày</h2>
              <p className="mt-1 text-sm text-muted-foreground">24 kỳ gần nhất có giao dịch</p>
            </div>
            <Link to="/reports" className="inline-flex items-center gap-1 text-sm font-semibold text-primary">Xem báo cáo <ArrowRight className="size-4" aria-hidden /></Link>
          </div>
          {revenue.isPending ? <LoadingBlock className="mt-6" rows={4} /> : revenue.isError ? <ErrorState onRetry={() => revenue.refetch()} /> : revenue.data.series.length === 0 ? <EmptyState title="Chưa có doanh thu" description="Tạo phiếu xuất hàng để bắt đầu theo dõi." /> : (
            <div className="mt-6 h-64 min-w-0" role="img" aria-label="Biểu đồ doanh thu theo ngày, số liệu chi tiết tại trang Báo cáo">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={revenue.data.series.slice(-24)} margin={{ left: 2, right: 12, top: 5, bottom: 0 }}>
                  <CartesianGrid vertical={false} stroke="#e0e8e9" strokeDasharray="4 4" />
                  <XAxis dataKey="period" axisLine={false} tickLine={false} tick={{ fontSize: 11 }} tickFormatter={(value: string) => value.slice(5)} minTickGap={30} dy={8} />
                  <YAxis width={65} axisLine={false} tickLine={false} tick={{ fontSize: 11 }} tickFormatter={(value) => formatVndCompact(Number(value))} />
                  <Tooltip formatter={(value) => [formatVnd(Number(value)), "Doanh thu"]} contentStyle={{ borderRadius: 10, borderColor: "#e0e8e9" }} />
                  <Area type="monotone" dataKey="revenue" stroke="#087f70" strokeWidth={2.5} fill="#d9eee6" animationDuration={400} />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </section>

        <section className="rounded-xl bg-[#173b47] p-5 text-white sm:p-6 xl:col-span-4">
          <Warehouse className="size-7 text-emerald-200" strokeWidth={1.5} aria-hidden />
          <h2 className="mt-4 text-lg font-semibold">Tình trạng kho hàng</h2>
          <p className="mt-1 text-sm text-slate-300">Giá trị tồn kho hiện tại</p>
          <p className="mt-2 text-[28px] font-semibold tnum">{formatVndCompact(d.totalInventoryValue)}</p>
          <div className="mt-5 flex h-3 gap-1 overflow-hidden rounded-full bg-white/10" aria-hidden>
            {states.map((state) => <span key={state.label} style={{ background: state.color, width: `${d.totalProducts ? state.count / d.totalProducts * 100 : 0}%` }} />)}
          </div>
          <dl className="mt-4 space-y-3">
            {states.map((state) => (
              <div key={state.label} className="flex items-center gap-2 text-sm">
                <span className="size-2.5 rounded-full" style={{ background: state.color }} aria-hidden />
                <dt className="text-slate-200">{state.label}</dt>
                <dd className="ml-auto font-semibold tnum">{formatNumber(state.count)}</dd>
              </div>
            ))}
          </dl>
          <Link to="/alerts" className="mt-5 inline-flex items-center gap-2 border-b border-white/30 pb-1 text-sm font-medium text-emerald-100">Kiểm tra hàng cần nhập <ArrowRight className="size-4" aria-hidden /></Link>
        </section>
      </div>

      <div className="grid gap-5 xl:grid-cols-12">
        <section className="surface-card p-5 sm:p-6 xl:col-span-5">
          <div className="flex items-center justify-between gap-3">
            <h2 className="text-lg font-semibold">Tồn kho thấp nhất</h2>
            <Link to="/alerts" className="text-sm font-semibold text-primary">Xem tất cả</Link>
          </div>
          {d.topLowestStock.length === 0 ? <EmptyState title="Kho đang trống" description="Thêm sản phẩm để theo dõi tồn kho." /> : (
            <div className="mt-4 divide-y divide-border">
              {d.topLowestStock.map((product) => (
                <Link key={product.sku} to="/products" search={{ sku: product.sku }} className="flex items-center gap-3 py-4 hover:bg-muted/50">
                  <div className="grid size-10 shrink-0 place-items-center rounded-lg bg-accent text-primary"><Boxes className="size-5" aria-hidden /></div>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-semibold">{product.name}</p>
                    <p className="mt-1 text-xs text-muted-foreground">{product.sku}</p>
                  </div>
                  <div className="shrink-0 text-right">
                    <p className="mb-1 text-base font-semibold tnum">{formatNumber(product.stock)} <span className="text-xs font-normal text-muted-foreground">còn lại</span></p>
                    <StockStatusBadge status={product.status} />
                  </div>
                </Link>
              ))}
            </div>
          )}
        </section>

        <section className="surface-card min-w-0 p-5 sm:p-6 xl:col-span-7">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-lg font-semibold">Hoạt động gần đây</h2>
            <Link to="/transactions" className="text-sm font-semibold text-primary">Xem lịch sử</Link>
          </div>
          <div className="mt-3 flex flex-wrap gap-4 text-xs text-muted-foreground">
            <span className="inline-flex items-center gap-1"><ArrowDownLeft className="size-4 text-primary" aria-hidden /> Đã nhập {formatNumber(d.totalInQuantity)}</span>
            <span className="inline-flex items-center gap-1"><ArrowUpRight className="size-4 text-blue-600" aria-hidden /> Đã xuất {formatNumber(d.totalOutQuantity)}</span>
          </div>
          {d.recentTransactions.length === 0 ? <EmptyState title="Chưa có giao dịch" description="Tạo phiếu nhập hoặc xuất để ghi nhận hoạt động." /> : (
            <div className="mt-4 overflow-x-auto">
              <Table className="min-w-[510px]">
                <TableHeader><TableRow><TableHead>Giao dịch / Sản phẩm</TableHead><TableHead>Loại</TableHead><TableHead className="text-right">Số lượng</TableHead><TableHead className="text-right">Thành tiền</TableHead></TableRow></TableHeader>
                <TableBody>
                  {d.recentTransactions.map((tx) => (
                    <TableRow key={tx.id}>
                      <TableCell><p className="max-w-60 truncate font-medium">{tx.productName}</p><p className="mt-1 text-xs text-muted-foreground">{tx.id} · {formatDateTime(tx.createdAt)}</p></TableCell>
                      <TableCell><TransactionTypeBadge type={tx.type} /></TableCell>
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
