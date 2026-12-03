import { createFileRoute } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip as RTooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/basic";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PageHeader } from "@/components/layout/PageHeader";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { reportApi } from "@/services/api";
import { formatNumber, formatVnd, formatVndCompact } from "@/lib/format";

export const Route = createFileRoute("/reports")({
  head: () => ({ meta: [{ title: "Báo cáo doanh thu — StockFlow" }] }),
  component: ReportsPage,
});

function ReportsPage() {
  const [granularity, setGranularity] = useState<"daily" | "monthly">("daily");

  const reportQuery = useQuery({
    queryKey: ["revenue", granularity],
    queryFn: () =>
      granularity === "daily" ? reportApi.getDailyRevenue() : reportApi.getMonthlyRevenue(),
  });

  if (reportQuery.isPending) {
    return (
      <div className="space-y-5">
        <PageHeader title="Báo cáo doanh thu & tồn kho" />
        <LoadingBlock rows={6} />
      </div>
    );
  }

  if (reportQuery.isError) {
    return (
      <div className="space-y-5">
        <PageHeader title="Báo cáo doanh thu & tồn kho" />
        <ErrorState onRetry={() => reportQuery.refetch()} />
      </div>
    );
  }

  const { summary, series } = reportQuery.data;

  return (
    <div className="space-y-5">
      <PageHeader
        title="Báo cáo doanh thu & giá trị tồn kho"
        actions={
          <Tabs
            value={granularity}
            onValueChange={(v) => setGranularity(v as "daily" | "monthly")}
          >
            <TabsList>
              <TabsTrigger value="daily">Theo ngày</TabsTrigger>
              <TabsTrigger value="monthly">Theo tháng</TabsTrigger>
            </TabsList>
          </Tabs>
        }
      />

      <div className="rounded-md border border-primary/20 bg-primary/5 px-4 py-2.5 text-xs text-slate-700">
        <strong>Quy ước nghiệp vụ:</strong> {summary.note}
      </div>

      <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="surface-card p-4">
          <p className="text-xs text-muted-foreground">Tổng doanh thu (OUT hiệu lực)</p>
          <p className="mt-1 text-xl font-bold text-primary tnum">
            {formatVnd(summary.totalRevenue)}
          </p>
        </div>
        <div className="surface-card p-4">
          <p className="text-xs text-muted-foreground">Tổng giá trị hàng tồn kho</p>
          <p className="mt-1 text-xl font-bold text-slate-950 tnum">
            {formatVndCompact(summary.totalInventoryValue)}
          </p>
        </div>
        <div className="surface-card p-4">
          <p className="text-xs text-muted-foreground">Tổng SL Nhập / Xuất (ACTIVE)</p>
          <p className="mt-1 text-xl font-bold text-slate-950 tnum">
            +{formatNumber(summary.totalInQuantity)} / -{formatNumber(summary.totalOutQuantity)}
          </p>
        </div>
        <div className="surface-card p-4">
          <p className="text-xs text-muted-foreground">Giao dịch (Hiệu lực / Hoàn tác)</p>
          <p className="mt-1 text-xl font-bold text-slate-950 tnum">
            {formatNumber(summary.activeTransactions)} / {formatNumber(summary.undoneTransactions)}
          </p>
        </div>
      </section>

      <section className="surface-card p-5">
        <h2 className="text-base font-semibold">
          Biểu đồ doanh thu {granularity === "daily" ? "theo ngày" : "theo tháng"}
        </h2>
        {series.length === 0 ? (
          <EmptyState
            title="Chưa có dữ liệu doanh thu"
            description="Thực hiện giao dịch xuất kho (OUT) để ghi nhận doanh thu."
          />
        ) : (
          <div className="mt-4 h-[300px] w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={series.slice(-24)}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="period" tick={{ fontSize: 11 }} />
                <YAxis
                  tick={{ fontSize: 11 }}
                  tickFormatter={(v) => formatVndCompact(Number(v))}
                />
                <RTooltip
                  formatter={(val) => [formatVnd(Number(val)), "Doanh thu"]}
                  labelFormatter={(lbl) => `Kỳ: ${lbl}`}
                />
                <Legend />
                <Bar dataKey="revenue" name="Doanh thu (VND)" fill="#0878b8" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </section>

      <section className="surface-card p-5">
        <h2 className="text-base font-semibold">Bảng chi tiết theo kỳ</h2>
        {series.length === 0 ? (
          <EmptyState title="Không có bản ghi" description="Chưa có kỳ thống kê nào." />
        ) : (
          <div className="mt-4 overflow-x-auto rounded-md border border-border">
            <Table className="min-w-[680px]">
              <TableHeader>
                <TableRow>
                  <TableHead>Kỳ ({granularity === "daily" ? "Ngày" : "Tháng"})</TableHead>
                  <TableHead className="text-right">Doanh thu (VND)</TableHead>
                  <TableHead className="text-right">SL Nhập</TableHead>
                  <TableHead className="text-right">SL Xuất</TableHead>
                  <TableHead className="text-right">GD Hiệu lực</TableHead>
                  <TableHead className="text-right">GD Hoàn tác</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {series.map((row) => (
                  <TableRow key={row.period}>
                    <TableCell className="font-mono text-xs font-medium">{row.period}</TableCell>
                    <TableCell className="text-right font-semibold text-primary tnum">
                      {formatVnd(row.revenue)}
                    </TableCell>
                    <TableCell className="text-right text-emerald-700 tnum">
                      +{formatNumber(row.totalInQuantity)}
                    </TableCell>
                    <TableCell className="text-right tnum">
                      -{formatNumber(row.totalOutQuantity)}
                    </TableCell>
                    <TableCell className="text-right tnum">
                      {formatNumber(row.totalTransactions)}
                    </TableCell>
                    <TableCell className="text-right text-muted-foreground tnum">
                      {formatNumber(row.undoneTransactions)}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        )}
      </section>
    </div>
  );
}
