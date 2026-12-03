import { createFileRoute } from "@tanstack/react-router";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { CheckCircle2, Play, RefreshCw, ShieldCheck } from "lucide-react";
import { toast } from "sonner";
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
  Button,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/basic";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PageHeader } from "@/components/layout/PageHeader";
import { ErrorState, LoadingBlock } from "@/components/common/states";
import { systemApi } from "@/services/api";
import { formatDateTime, formatNumber } from "@/lib/format";

export const Route = createFileRoute("/system")({
  head: () => ({ meta: [{ title: "Hệ thống & Thành viên — StockFlow" }] }),
  component: SystemPage,
});

function SystemPage() {
  const qc = useQueryClient();
  const [demoOutput, setDemoOutput] = useState<{ member: string; data: unknown } | null>(null);
  const [confirmResetOpen, setConfirmResetOpen] = useState(false);

  const health = useQuery({ queryKey: ["health"], queryFn: () => systemApi.getHealth() });
  const consistency = useQuery({
    queryKey: ["consistency"],
    queryFn: () => systemApi.checkConsistency(),
  });
  const modules = useQuery({ queryKey: ["modules"], queryFn: () => systemApi.getModules() });
  const logs = useQuery({ queryKey: ["logs"], queryFn: () => systemApi.getLogs() });

  const resetMutation = useMutation({
    mutationFn: () => systemApi.resetData(),
    onSuccess: () => {
      toast.success("Đã khôi phục dữ liệu mẫu ban đầu (backend/data/sample).");
      setConfirmResetOpen(false);
      void qc.invalidateQueries();
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Khôi phục thất bại."),
  });

  const pingMutation = useMutation({
    mutationFn: () => systemApi.ping(),
    onSuccess: (r) => toast.success(`Java 17 API ổn định · ${r.latencyMs} ms.`),
    onError: (err) => toast.error(err instanceof Error ? err.message : "Không kết nối được API."),
  });

  const runDemoMutation = useMutation({
    mutationFn: (id: string) => systemApi.runMemberDemo(id, {}),
    onSuccess: (data, id) => {
      setDemoOutput({ member: id, data });
      toast.success(`Đã chạy demo module ${id.toUpperCase()}.`);
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Chạy demo lỗi."),
  });

  return (
    <div className="space-y-5">
      <PageHeader title="Hệ thống và dữ liệu" />

      <Tabs defaultValue="members" className="space-y-4">
        <TabsList>
          <TabsTrigger value="members">4 Thành viên & Demo API</TabsTrigger>
          <TabsTrigger value="data">Dữ liệu & Trạng thái</TabsTrigger>
          <TabsTrigger value="logs">Nhật ký thao tác</TabsTrigger>
        </TabsList>

        <TabsContent value="members" className="space-y-4">
          <section className="surface-card p-5">
            <h2 className="text-base font-semibold">Phân công nhóm 4 thành viên (Topic 09)</h2>
            <p className="mt-1 text-sm text-muted-foreground">
              Mỗi thành viên phụ trách một module Java độc lập trong <code className="font-mono">backend/members/</code> kèm
              demo và unit tests riêng.
            </p>

            {modules.isPending ? (
              <LoadingBlock rows={4} className="mt-4" />
            ) : modules.isError ? (
              <ErrorState onRetry={() => modules.refetch()} />
            ) : (
              <div className="mt-4 overflow-x-auto rounded-md border border-border">
                <Table className="min-w-[680px]">
                  <TableHeader>
                    <TableRow>
                      <TableHead>ID</TableHead>
                      <TableHead>MSSV</TableHead>
                      <TableHead>Họ và tên</TableHead>
                      <TableHead>Phụ trách</TableHead>
                      <TableHead>Thư mục</TableHead>
                      <TableHead className="text-right">Demo</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {modules.data.map((m) => (
                      <TableRow key={m.id}>
                        <TableCell className="font-mono text-xs font-bold uppercase">
                          {m.id}
                        </TableCell>
                        <TableCell className="font-mono text-xs">{m.studentId}</TableCell>
                        <TableCell className="font-medium">{m.name}</TableCell>
                        <TableCell className="text-sm text-muted-foreground">
                          {m.responsibility}
                        </TableCell>
                        <TableCell className="font-mono text-sm text-muted-foreground">
                          {m.folder}
                        </TableCell>
                        <TableCell className="text-right">
                          <Button
                            size="sm"
                            variant="outline"
                            className="gap-1.5"
                            disabled={runDemoMutation.isPending}
                            onClick={() => runDemoMutation.mutate(m.id)}
                          >
                            <Play className="h-3.5 w-3.5" aria-hidden />
                            Chạy demo
                          </Button>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
            )}

            {demoOutput ? (
              <div className="mt-4">
                <p className="text-xs font-semibold text-primary">
                  Kết quả POST /api/demo/{demoOutput.member}:
                </p>
                <pre className="mt-1 max-h-[340px] overflow-auto rounded-md border border-border bg-slate-950 p-3 font-mono text-xs text-slate-100">
                  {JSON.stringify(demoOutput.data, null, 2)}
                </pre>
              </div>
            ) : null}
          </section>
        </TabsContent>

        <TabsContent value="data" className="space-y-4">
          <section className="surface-card p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-base font-semibold">Trạng thái Backend Java 17 & Lưu trữ CSV</h2>
              <div className="flex items-center gap-2">
                <Button
                  size="sm"
                  variant="outline"
                  className="gap-1.5"
                  onClick={() => pingMutation.mutate()}
                  disabled={pingMutation.isPending}
                >
                  <RefreshCw className="h-4 w-4" aria-hidden />
                  Ping API
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  className="gap-1.5"
                  onClick={() => void consistency.refetch()}
                  disabled={consistency.isFetching}
                >
                  <ShieldCheck className="h-4 w-4" aria-hidden />
                  Kiểm tra nhất quán (M1)
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  className="gap-1.5"
                  onClick={() => setConfirmResetOpen(true)}
                  disabled={resetMutation.isPending}
                >
                  <RefreshCw className="h-4 w-4" aria-hidden />
                  {resetMutation.isPending ? "Đang khôi phục…" : "Khôi phục dữ liệu mẫu"}
                </Button>
              </div>
            </div>

            {health.isPending ? (
              <LoadingBlock rows={4} className="mt-4" />
            ) : health.isError ? (
              <ErrorState onRetry={() => health.refetch()} />
            ) : (
              <dl className="mt-4 grid gap-3 sm:grid-cols-3">
                <div className="rounded-md border border-border p-3">
                  <dt className="text-sm text-muted-foreground">Runtime</dt>
                  <dd className="mt-1 font-mono text-sm font-bold">{health.data.runtime}</dd>
                </div>
                <div className="rounded-md border border-border p-3">
                  <dt className="text-sm text-muted-foreground">Sản phẩm / Giao dịch</dt>
                  <dd className="mt-1 font-mono text-sm font-bold tnum">
                    {formatNumber(health.data.productCount)} /{" "}
                    {formatNumber(health.data.transactionCount)}
                  </dd>
                </div>
                <div className="rounded-md border border-border p-3">
                  <dt className="text-sm text-muted-foreground">Toàn vẹn & Nhất quán DSA</dt>
                  <dd className="mt-1 font-mono text-sm font-bold text-primary">
                    AVL: {health.data.avlBalanced ? "OK" : "ERR"} · Heap:{" "}
                    {health.data.heapValid ? "OK" : "ERR"} · Sync:{" "}
                    {health.data.consistent ? "OK" : "ERR"}
                  </dd>
                </div>
              </dl>
            )}

            {consistency.data ? (
              <div className="mt-4 rounded-md border border-primary/20 bg-primary/5 p-3 text-xs">
                <p className="flex items-center gap-1.5 font-semibold text-primary">
                  <CheckCircle2 className="h-4 w-4" aria-hidden />
                  DataConsistencyChecker (M1):{" "}
                  {consistency.data.consistent
                    ? "Nhất quán hoàn toàn (0 sai lệch)"
                    : `Phát hiện ${consistency.data.issueCount} vấn đề`}
                </p>
                <p className="mt-1 font-mono text-slate-600 tnum">
                  HashTable={formatNumber(consistency.data.hashTableSize)} · AVL=
                  {formatNumber(consistency.data.avlSize)} · MinHeap=
                  {formatNumber(consistency.data.heapSize)}
                </p>
              </div>
            ) : null}
          </section>
        </TabsContent>

        <TabsContent value="logs">
          <section className="surface-card p-5">
            <h2 className="text-base font-semibold">Nhật ký thao tác gần đây</h2>
            {logs.isPending ? (
              <LoadingBlock rows={5} className="mt-4" />
            ) : logs.isError ? (
              <ErrorState onRetry={() => logs.refetch()} />
            ) : (
              <div className="mt-4 space-y-2">
                {logs.data.map((entry) => (
                  <div
                    key={entry.id}
                    className="flex flex-wrap items-center justify-between gap-2 rounded-md border border-border px-3 py-2 text-xs"
                  >
                    <div className="flex items-center gap-2">
                      <span className="font-mono font-semibold text-primary">{entry.source}</span>
                      <span>{entry.message}</span>
                    </div>
                    <span className="text-muted-foreground">{formatDateTime(entry.at)}</span>
                  </div>
                ))}
              </div>
            )}
          </section>
        </TabsContent>
      </Tabs>

      <AlertDialog open={confirmResetOpen} onOpenChange={setConfirmResetOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Khôi phục dữ liệu mẫu ban đầu?</AlertDialogTitle>
            <AlertDialogDescription>
              Thao tác này sẽ ghi đè toàn bộ <code className="font-mono">backend/data/local/</code>{" "}
              bằng 10.000 sản phẩm và 120 giao dịch gốc từ{" "}
              <code className="font-mono">backend/data/sample/</code>. Mọi sản phẩm và giao dịch bạn
              thêm trước đó sẽ bị xóa.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Hủy</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive text-white hover:bg-destructive/90"
              onClick={() => resetMutation.mutate()}
              disabled={resetMutation.isPending}
            >
              {resetMutation.isPending ? "Đang khôi phục…" : "Xác nhận khôi phục"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
