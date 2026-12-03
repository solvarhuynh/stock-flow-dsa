import { createFileRoute } from "@tanstack/react-router";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Download, Play } from "lucide-react";
import { toast } from "sonner";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip as RTooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  Button,
  Checkbox,
  Input,
  Label,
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
import { PageHeader } from "@/components/layout/PageHeader";
import { EmptyState } from "@/components/common/states";
import { benchmarkApi } from "@/services/api";
import { benchmarkInfo, formatMs, formatNumber, operationLabel } from "@/lib/format";
import type { BenchmarkOperation } from "@/core/types";

export const Route = createFileRoute("/performance")({
  head: () => ({ meta: [{ title: "Đánh giá hiệu năng — StockFlow" }] }),
  component: PerformancePage,
});

const AVAILABLE_SIZES = [100, 1000, 10000, 100000];

function PerformancePage() {
  const qc = useQueryClient();
  const [operation, setOperation] = useState<BenchmarkOperation>("hash_lookup");
  const [sizes, setSizes] = useState<number[]>([100, 1000, 10000]);
  const [iterations, setIterations] = useState("25");
  const [warmup, setWarmup] = useState(true);

  const history = useQuery({
    queryKey: ["bench-history"],
    queryFn: () => benchmarkApi.getHistory(),
  });

  const run = useMutation({
    mutationFn: () =>
      benchmarkApi.run({
        operation,
        sizes: [...sizes].sort((a, b) => a - b),
        iterations: Number(iterations) || 20,
        warmup,
      }),
    onSuccess: () => {
      toast.success("Đo hiệu năng thực tế trên JVM Java 17 hoàn tất.");
      void qc.invalidateQueries({ queryKey: ["bench-history"] });
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Đo thất bại."),
  });

  const rows = (history.data ?? []).filter((b) => b.operation === operation);
  const latestBySize = Object.values(
    rows.reduce<Record<number, (typeof rows)[number]>>((acc, item) => {
      acc[item.datasetSize] = item;
      return acc;
    }, {}),
  ).sort((a, b) => a.datasetSize - b.datasetSize);

  const chartData = latestBySize.map((r) => ({
    size: formatNumber(r.datasetSize),
    dsa: r.dsaMeanMs,
    baseline: r.baselineMeanMs,
  }));

  const info = benchmarkInfo[operation];

  const toggleSize = (sz: number) => {
    setSizes((prev) =>
      prev.includes(sz) ? prev.filter((x) => x !== sz) : [...prev, sz].sort((a, b) => a - b),
    );
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Đánh giá hiệu năng thuật toán (Java 17 Benchmark)"
        actions={
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              className="gap-1.5"
              onClick={() => void benchmarkApi.export("csv")}
            >
              <Download className="h-4 w-4" aria-hidden />
              CSV
            </Button>
            <Button
              variant="outline"
              size="sm"
              className="gap-1.5"
              onClick={() => void benchmarkApi.export("json")}
            >
              <Download className="h-4 w-4" aria-hidden />
              JSON
            </Button>
            <Button
              onClick={() => run.mutate()}
              disabled={run.isPending || sizes.length === 0}
              className="gap-1.5"
            >
              <Play className="h-4 w-4" aria-hidden />
              {run.isPending ? "Đang đo trên JVM…" : "Chạy benchmark"}
            </Button>
          </div>
        }
      />

      <section className="surface-card p-5">
        <div className="grid gap-4 md:grid-cols-12">
          <div className="space-y-1 md:col-span-5">
            <Label>Bài toán so sánh</Label>
            <Select
              value={operation}
              onValueChange={(v) => setOperation(v as BenchmarkOperation)}
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {(Object.keys(operationLabel) as BenchmarkOperation[]).map((op) => (
                  <SelectItem key={op} value={op}>
                    {operationLabel[op]}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <p className="text-xs text-muted-foreground">{info.description}</p>
          </div>

          <div className="space-y-1 md:col-span-4">
            <Label>Kích thước bộ dữ liệu (số sản phẩm)</Label>
            <div className="flex flex-wrap gap-3 pt-1.5">
              {AVAILABLE_SIZES.map((sz) => (
                <label key={sz} className="flex items-center gap-1.5 text-xs">
                  <Checkbox
                    checked={sizes.includes(sz)}
                    onCheckedChange={() => toggleSize(sz)}
                  />
                  <span className="font-mono tnum">{formatNumber(sz)}</span>
                </label>
              ))}
            </div>
          </div>

          <div className="space-y-1 md:col-span-3">
            <Label htmlFor="bench-iter">Số lần lặp & Warmup</Label>
            <div className="flex items-center gap-3">
              <Input
                id="bench-iter"
                type="number"
                min={1}
                max={500}
                value={iterations}
                onChange={(e) => setIterations(e.target.value)}
                className="w-24 tnum"
              />
              <label className="flex items-center gap-1.5 text-xs">
                <Checkbox checked={warmup} onCheckedChange={(v) => setWarmup(Boolean(v))} />
                JVM Warmup
              </label>
            </div>
          </div>
        </div>
        <p className="mt-3 text-xs text-muted-foreground">
          Đo bằng <code className="font-mono">System.nanoTime()</code> trực tiếp trong backend Java
          17 (không tính HTTP, JSON, CSV I/O hay render trình duyệt).
        </p>
      </section>

      {chartData.length === 0 ? (
        <section className="surface-card p-6">
          <EmptyState
            title="Chưa có dữ liệu đo cho phép thử này"
            description="Nhấn 'Chạy benchmark' để thực thi đo đạc trực tiếp trên Java 17."
          />
        </section>
      ) : (
        <>
          <div className="grid gap-5 lg:grid-cols-2">
            <section className="surface-card p-5">
              <h2 className="text-sm font-semibold">Biểu đồ đường: DSA vs Cách duyệt thường (ms)</h2>
              <div className="mt-4 h-[260px] w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={chartData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="size" tick={{ fontSize: 11 }} />
                    <YAxis tick={{ fontSize: 11 }} />
                    <RTooltip formatter={(v) => formatMs(Number(v))} />
                    <Legend />
                    <Line type="monotone" dataKey="dsa" name={info.dsa} stroke="#0878b8" strokeWidth={2.5} />
                    <Line type="monotone" dataKey="baseline" name={info.baseline} stroke="#da1e28" strokeWidth={2} />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </section>

            <section className="surface-card p-5">
              <h2 className="text-sm font-semibold">So sánh trực tiếp theo quy mô (ms)</h2>
              <div className="mt-4 h-[260px] w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={chartData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="size" tick={{ fontSize: 11 }} />
                    <YAxis tick={{ fontSize: 11 }} />
                    <RTooltip formatter={(v) => formatMs(Number(v))} />
                    <Legend />
                    <Bar dataKey="dsa" name={info.dsa} fill="#0878b8" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="baseline" name={info.baseline} fill="#da1e28" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </section>
          </div>

          <section className="surface-card p-5">
            <h2 className="text-base font-semibold">Bảng kết quả thực nghiệm (tách Build / Query / Update)</h2>
            <div className="mt-4 overflow-x-auto rounded-md border border-border">
              <Table className="min-w-[760px]">
                <TableHeader>
                  <TableRow>
                    <TableHead>Quy mô (N)</TableHead>
                    <TableHead className="text-right">DSA Query</TableHead>
                    <TableHead className="text-right">Baseline Query</TableHead>
                    <TableHead className="text-right">Nhanh hơn</TableHead>
                    <TableHead className="text-right">Build DSA</TableHead>
                    <TableHead className="text-right">Update DSA</TableHead>
                    <TableHead>Độ phức tạp</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {latestBySize.map((r) => (
                    <TableRow key={`${r.operation}-${r.datasetSize}`}>
                      <TableCell className="font-mono font-semibold tnum">
                        {formatNumber(r.datasetSize)}
                      </TableCell>
                      <TableCell className="text-right font-semibold text-primary tnum">
                        {formatMs(r.dsaMeanMs)}
                      </TableCell>
                      <TableCell className="text-right text-destructive tnum">
                        {formatMs(r.baselineMeanMs)}
                      </TableCell>
                      <TableCell className="text-right font-bold tnum">{r.speedup}x</TableCell>
                      <TableCell className="text-right text-xs text-muted-foreground tnum">
                        {formatMs(r.buildTimeMs)}
                      </TableCell>
                      <TableCell className="text-right text-xs text-muted-foreground tnum">
                        {formatMs(r.updateTimeMs)}
                      </TableCell>
                      <TableCell className="font-mono text-xs">
                        {r.dsaComplexity} vs {r.baselineComplexity}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          </section>
        </>
      )}
    </div>
  );
}
