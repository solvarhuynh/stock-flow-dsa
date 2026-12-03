import { AlgorithmGuide } from "@/components/common/AlgorithmGuide";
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
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PageHeader } from "@/components/layout/PageHeader";
import { EmptyState } from "@/components/common/states";
import { benchmarkApi } from "@/services/api";
import { benchmarkInfo, formatMs, formatNumber, operationLabel } from "@/lib/format";
import type { BenchmarkOperation, M1HashBenchmarkReport } from "@/core/types";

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
  const [m1Report, setM1Report] = useState<M1HashBenchmarkReport | null>(null);

  const runM1Suite = useMutation({
    mutationFn: () =>
      benchmarkApi.runM1HashSuite({
        sizes: [100, 1000, 10000, 100000],
        iterations: 30,
        warmup: true,
      }),
    onSuccess: (data) => {
      setM1Report(data);
      toast.success("Hoàn tất benchmark chuyên sâu M1 (Linear vs Binary vs Hash Table).");
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Chạy benchmark M1 thất bại."),
  });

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
        title="Đo hiệu năng thuật toán"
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

      <AlgorithmGuide title="Cách đọc kết quả đo hiệu năng" steps={["Chọn phép toán và chạy đo để làm nóng JVM trước khi ghi nhận thời gian.", "So sánh cùng kích thước đầu vào, cùng phép toán giữa DSA và phương pháp cơ sở.", "Nhận xét xu hướng theo n; thời gian thực tế còn phụ thuộc máy, JVM và nhiễu đo."]} complexity="Bộ đo tổng hợp gồm tra SKU, tìm khoảng giá, xem tồn thấp nhất và lấy Top K; không có phép đo Stack riêng." />

      <Tabs defaultValue="general" className="space-y-4">
        <TabsList>
          <TabsTrigger value="general">So sánh 4 phép toán</TabsTrigger>
          <TabsTrigger value="m1-deep">Chuyên sâu M1: Linear vs Binary vs Hash Table</TabsTrigger>
        </TabsList>

        <TabsContent value="general" className="space-y-5">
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
            <p className="text-sm text-muted-foreground">{info.description}</p>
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
        <p className="mt-3 text-sm text-muted-foreground">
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
                    <Line type="monotone" dataKey="dsa" name={info.dsa} stroke="#087f70" strokeWidth={2.5} />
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
                    <Bar dataKey="dsa" name={info.dsa} fill="#087f70" radius={[4, 4, 0, 0]} />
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
                      <TableCell className="text-right text-sm text-muted-foreground tnum">
                        {formatMs(r.buildTimeMs)}
                      </TableCell>
                      <TableCell className="text-right text-sm text-muted-foreground tnum">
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
        </TabsContent>

        <TabsContent value="m1-deep" className="space-y-5">
          <section className="surface-card p-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold">
                  Benchmark chuyên sâu M1 — Linear Search vs Binary Search vs Custom Hash Table
                </h2>
                <p className="text-sm text-muted-foreground">
                  Đo trên 100 / 1.000 / 10.000 / 100.000 sản phẩm: tìm tồn tại (Hit), không tồn tại
                  (Miss), thêm/xóa, tách riêng thời gian Build/Sort, ảnh hưởng Load Factor và phân bố khóa.
                </p>
              </div>
              <Button
                onClick={() => runM1Suite.mutate()}
                disabled={runM1Suite.isPending}
                className="gap-1.5"
              >
                <Play className="h-4 w-4" aria-hidden />
                {runM1Suite.isPending ? "Đang đo 100..100.000 SP…" : "Chạy bộ đo chuyên sâu M1"}
              </Button>
            </div>

            {!m1Report ? (
              <div className="mt-4">
                <EmptyState
                  title="Chưa chạy bộ đo chuyên sâu M1"
                  description="Nhấn nút trên để thực thi trực tiếp HashBenchmark trên JVM Java 17."
                />
              </div>
            ) : (
              <div className="mt-5 space-y-6">
                <div>
                  <h3 className="text-sm font-semibold">
                    1. So sánh Linear Search vs Binary Search vs ProductHashTable (ms)
                  </h3>
                  <div className="mt-2 overflow-x-auto rounded-md border border-border">
                    <Table className="min-w-[860px]">
                      <TableHeader>
                        <TableRow>
                          <TableHead>Quy mô (N)</TableHead>
                          <TableHead className="text-right">Linear Hit</TableHead>
                          <TableHead className="text-right">Binary Hit</TableHead>
                          <TableHead className="text-right">Hash Hit</TableHead>
                          <TableHead className="text-right">Linear Miss</TableHead>
                          <TableHead className="text-right">Hash Miss</TableHead>
                          <TableHead className="text-right">Build Hash</TableHead>
                          <TableHead className="text-right">Sort Binary</TableHead>
                          <TableHead className="text-right">Collisions / MaxCh</TableHead>
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {m1Report.scalingComparison.map((r) => (
                          <TableRow key={r.datasetSize}>
                            <TableCell className="font-mono font-semibold tnum">
                              {formatNumber(r.datasetSize)}
                            </TableCell>
                            <TableCell className="text-right text-destructive tnum">
                              {formatMs(r.linearHitMs)}
                            </TableCell>
                            <TableCell className="text-right tnum">{formatMs(r.binaryHitMs)}</TableCell>
                            <TableCell className="text-right font-semibold text-primary tnum">
                              {formatMs(r.hashHitMs)}
                            </TableCell>
                            <TableCell className="text-right text-destructive tnum">
                              {formatMs(r.linearMissMs)}
                            </TableCell>
                            <TableCell className="text-right font-semibold text-primary tnum">
                              {formatMs(r.hashMissMs)}
                            </TableCell>
                            <TableCell className="text-right text-sm text-muted-foreground tnum">
                              {formatMs(r.hashBuildMs)}
                            </TableCell>
                            <TableCell className="text-right text-sm text-muted-foreground tnum">
                              {formatMs(r.binarySortMs)}
                            </TableCell>
                            <TableCell className="text-right font-mono text-xs tnum">
                              {formatNumber(r.collisionEntries)} / {r.maxChainLength}
                            </TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </div>
                </div>

                <div>
                  <h3 className="text-sm font-semibold">2. Ảnh hưởng của ngưỡng Load Factor (N = 10.000)</h3>
                  <div className="mt-2 overflow-x-auto rounded-md border border-border">
                    <Table className="min-w-[740px]">
                      <TableHeader>
                        <TableRow>
                          <TableHead>Ngưỡng LF</TableHead>
                          <TableHead className="text-right">Capacity</TableHead>
                          <TableHead className="text-right">LF thực tế</TableHead>
                          <TableHead className="text-right">Số Rehash</TableHead>
                          <TableHead className="text-right">Collisions</TableHead>
                          <TableHead className="text-right">Max Chain</TableHead>
                          <TableHead className="text-right">Hit</TableHead>
                          <TableHead className="text-right">Miss</TableHead>
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {m1Report.loadFactorImpact.map((r) => (
                          <TableRow key={r.threshold}>
                            <TableCell className="font-mono font-semibold tnum">{r.threshold}</TableCell>
                            <TableCell className="text-right tnum">{formatNumber(r.capacity)}</TableCell>
                            <TableCell className="text-right tnum">{r.actualLoadFactor}</TableCell>
                            <TableCell className="text-right tnum">{r.rehashCount}</TableCell>
                            <TableCell className="text-right tnum">
                              {formatNumber(r.collisionEntries)}
                            </TableCell>
                            <TableCell className="text-right font-semibold tnum">
                              {r.maxChainLength}
                            </TableCell>
                            <TableCell className="text-right text-primary tnum">
                              {formatMs(r.hitSearchMs)}
                            </TableCell>
                            <TableCell className="text-right tnum">{formatMs(r.missSearchMs)}</TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </div>
                </div>

                <div>
                  <h3 className="text-sm font-semibold">
                    3. Ảnh hưởng của phân bố khóa (Uniform vs Common Prefix vs Adversarial djb2 Collision)
                  </h3>
                  <div className="mt-2 overflow-x-auto rounded-md border border-border">
                    <Table className="min-w-[700px]">
                      <TableHeader>
                        <TableRow>
                          <TableHead>Phân bố khóa</TableHead>
                          <TableHead className="text-right">Bucket dùng</TableHead>
                          <TableHead className="text-right">Collisions</TableHead>
                          <TableHead className="text-right">Max Chain</TableHead>
                          <TableHead className="text-right">Avg Chain</TableHead>
                          <TableHead className="text-right">Hit Search</TableHead>
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {m1Report.keyDistributionImpact.map((r) => (
                          <TableRow key={r.distribution}>
                            <TableCell className="text-xs font-medium">{r.distribution}</TableCell>
                            <TableCell className="text-right tnum">{formatNumber(r.usedBuckets)}</TableCell>
                            <TableCell className="text-right tnum">
                              {formatNumber(r.collisionEntries)}
                            </TableCell>
                            <TableCell className="text-right font-bold tnum">{r.maxChainLength}</TableCell>
                            <TableCell className="text-right tnum">{r.avgChainLength}</TableCell>
                            <TableCell className="text-right font-semibold text-primary tnum">
                              {formatMs(r.avgHitSearchMs)}
                            </TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </div>
                </div>
              </div>
            )}
          </section>
        </TabsContent>
      </Tabs>
    </div>
  );
}
