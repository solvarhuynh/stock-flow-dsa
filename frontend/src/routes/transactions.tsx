import { Pagination } from "@/components/common/Pagination";
import { AlgorithmGuide } from "@/components/common/AlgorithmGuide";
import { createFileRoute } from "@tanstack/react-router";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { ArrowDownLeft, ArrowUpRight, RotateCcw } from "lucide-react";
import { toast } from "sonner";
import {
  Button,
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
import { PageHeader } from "@/components/layout/PageHeader";
import {
  ComplexityChip,
  StockStatusBadge,
  TransactionStatusBadge,
  TransactionTypeBadge,
} from "@/components/common/badges";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { inventoryApi, transactionApi } from "@/services/api";
import { formatDateTime, formatNumber, formatVnd } from "@/lib/format";
import type { Transaction } from "@/core/types";

export const Route = createFileRoute("/transactions")({
  head: () => ({ meta: [{ title: "Nhập / Xuất & Lịch sử — StockFlow" }] }),
  component: TransactionsPage,
});

function TransactionsPage() {
  const qc = useQueryClient();
  const [sku, setSku] = useState("SF-000001");
  const [txType, setTxType] = useState<"IN" | "OUT">("IN");
  const [quantity, setQuantity] = useState("5");
  const [note, setNote] = useState("");

  const [historyPage, setHistoryPage] = useState(1);
  const [filterSku, setFilterSku] = useState("");
  const [filterType, setFilterType] = useState("all");
  const [filterStatus, setFilterStatus] = useState("all");
  const [confirmUndoOpen, setConfirmUndoOpen] = useState(false);
  const [undoTarget, setUndoTarget] = useState<Transaction | null>(null);

  const previewProduct = useQuery({
    queryKey: ["tx-sku-preview", sku.trim()],
    queryFn: () => inventoryApi.lookupProduct(sku.trim()),
    enabled: sku.trim().length > 0,
  });

  const historyQuery = useQuery({
    queryKey: ["tx-history", filterSku, filterType, filterStatus],
    queryFn: () =>
      transactionApi.getHistory({
        sku: filterSku,
        type: filterType,
        status: filterStatus,
        limit: 0,
      }),
  });

  const submitTx = useMutation({
    mutationFn: () => {
      const qty = Number(quantity);
      if (!Number.isInteger(qty) || qty <= 0) {
        throw new Error("Số lượng phải là số nguyên dương lớn hơn 0.");
      }
      return txType === "IN"
        ? transactionApi.stockIn({ sku: sku.trim(), quantity: qty, note: note.trim() })
        : transactionApi.stockOut({ sku: sku.trim(), quantity: qty, note: note.trim() });
    },
    onSuccess: (res) => {
      toast.success(
        `${res.transaction.type === "IN" ? "Nhập" : "Xuất"} thành công ${res.transaction.id} · Tồn mới: ${formatNumber(res.product.stock)}.`,
      );
      setNote("");
      void qc.invalidateQueries();
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Giao dịch thất bại."),
  });

  const undoMutation = useMutation({
    mutationFn: () => transactionApi.undoLatest(undoTarget?.id),
    onSuccess: (res) => {
      toast.success(
        `Đã hoàn tác ${res.undoneTransaction.id} (${res.undoneTransaction.sku}) · Tồn khôi phục: ${formatNumber(res.product.stock)}.`,
      );
      setConfirmUndoOpen(false);
      void qc.invalidateQueries();
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Không thể hoàn tác."),
  });

  const history = historyQuery.data?.items ?? [];
  const pageCount = Math.max(1, Math.ceil(history.length / 20));
  const visiblePage = Math.min(historyPage, pageCount);
  const offset = (visiblePage - 1) * 20;

  const topUndoable = historyQuery.data?.topUndoable ?? null;
  const parsedQty = Number(quantity);
  const invalidQty = !Number.isInteger(parsedQty) || parsedQty <= 0;
  const currentProduct = previewProduct.data?.product ?? null;
  const exceedsStock =
    txType === "OUT" && currentProduct !== null && !invalidQty && parsedQty > currentProduct.stock;

  return (
    <div className="space-y-5">
      <PageHeader
        title="Nhập và xuất kho"
        actions={
          <Button
            variant="outline"
            className="gap-1.5"
            disabled={!topUndoable || undoMutation.isPending}
            onClick={() => { setUndoTarget(topUndoable); setConfirmUndoOpen(true); }}
          >
            <RotateCcw className="h-4 w-4" aria-hidden />
            {undoMutation.isPending ? "Đang hoàn tác…" : "Hoàn tác gần nhất"}
          </Button>
        }
      />

      <AlgorithmGuide title="Giải thích một giao dịch nhập, xuất và hoàn tác" steps={["Tra cứu SKU, kiểm tra số lượng và chặn xuất hàng vượt tồn kho.", "Cập nhật tồn kho, điều chỉnh Min Heap và đẩy giao dịch vào Stack.", "Hoàn tác giao dịch mới nhất theo LIFO, giữ lại lịch sử với trạng thái đã hoàn tác."]} complexity="Stack push/pop O(1) · Điều chỉnh Heap O(log n) · Toàn bộ yêu cầu còn chi phí lưu lịch sử CSV." />

      <div className="grid gap-5 xl:grid-cols-12">
        {/* Stock IN / OUT Form */}
        <section className="surface-card p-5 xl:col-span-7">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-base font-semibold">Tạo giao dịch nhập / xuất</h2>
            <ComplexityChip>M3 · TransactionService + MinHeap O(log n)</ComplexityChip>
          </div>

          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div className="space-y-1">
              <Label htmlFor="tx-sku">Mã SKU</Label>
              <Input
                id="tx-sku"
                value={sku}
                onChange={(e) => setSku(e.target.value)}
                placeholder="VD: SF-000001"
                className="font-mono"
              />
            </div>

            <div className="space-y-1">
              <Label>Loại giao dịch</Label>
              <div className="grid grid-cols-2 gap-2">
                <Button
                  type="button"
                  variant={txType === "IN" ? "default" : "outline"}
                  className="gap-1.5"
                  onClick={() => setTxType("IN")}
                >
                  <ArrowDownLeft className="h-4 w-4" aria-hidden />
                  Nhập (IN)
                </Button>
                <Button
                  type="button"
                  variant={txType === "OUT" ? "default" : "outline"}
                  className="gap-1.5"
                  onClick={() => setTxType("OUT")}
                >
                  <ArrowUpRight className="h-4 w-4" aria-hidden />
                  Xuất (OUT)
                </Button>
              </div>
            </div>

            <div className="space-y-1">
              <Label htmlFor="tx-qty">Số lượng</Label>
              <Input
                id="tx-qty"
                type="number"
                min={1}
                value={quantity}
                onChange={(e) => setQuantity(e.target.value)}
                className="tnum"
              />
            </div>

            <div className="space-y-1">
              <Label htmlFor="tx-note">Ghi chú</Label>
              <Input
                id="tx-note"
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="VD: Nhập lô mới / Bán đơn lẻ"
              />
            </div>
          </div>

          {previewProduct.data?.product ? (
            <div className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-md border border-border bg-muted/40 p-3 text-xs">
              <div>
                <span className="font-semibold text-slate-900">
                  {previewProduct.data.product.name}
                </span>{" "}
                · <span className="tnum">{formatVnd(previewProduct.data.product.price)}</span>
              </div>
              <div className="flex items-center gap-2">
                <span className="tnum">
                  Tồn hiện tại: <strong>{formatNumber(previewProduct.data.product.stock)}</strong>
                </span>
                <StockStatusBadge status={previewProduct.data.product.status} />
              </div>
            </div>
          ) : sku.trim().length > 0 && !previewProduct.isFetching ? (
            <p className="mt-3 text-xs text-destructive">Không tìm thấy SKU "{sku.trim()}".</p>
          ) : null}

          {exceedsStock ? (
            <p className="mt-3 text-xs font-medium text-destructive">
              Không thể xuất {formatNumber(parsedQty)} sản phẩm vì tồn kho hiện tại chỉ còn{" "}
              {formatNumber(currentProduct.stock)} (không cho phép tồn kho âm).
            </p>
          ) : invalidQty ? (
            <p className="mt-3 text-xs font-medium text-destructive">
              Số lượng phải là số nguyên dương lớn hơn 0.
            </p>
          ) : null}

          <div className="mt-4 flex justify-end">
            <Button
              onClick={() => submitTx.mutate()}
              disabled={submitTx.isPending || !currentProduct || invalidQty || exceedsStock}
            >
              {submitTx.isPending
                ? "Đang ghi giao dịch…"
                : txType === "IN"
                  ? "Xác nhận nhập hàng"
                  : "Xác nhận xuất hàng"}
            </Button>
          </div>
        </section>

        {/* Undo Stack Status Card */}
        <section className="surface-card flex flex-col justify-between p-5 xl:col-span-5">
          <div>
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-base font-semibold">Stack hoàn tác (Undo)</h2>
              <ComplexityChip>LIFO Stack · O(1)</ComplexityChip>
            </div>
            <p className="mt-1 text-sm text-muted-foreground">
              Lưu các giao dịch đang hiệu lực. Khi hoàn tác, tồn kho, Min Heap và doanh thu được cập
              nhật lại; lịch sử giữ dấu vết UNDONE.
            </p>

            <div className="mt-4 rounded-md border border-border bg-muted/30 p-3 text-xs">
              <p className="font-medium text-muted-foreground">
                Đỉnh Stack (giao dịch gần nhất · tổng{" "}
                {formatNumber(historyQuery.data?.undoStackSize ?? 0)} mục):
              </p>
              {topUndoable ? (
                <div className="mt-2 space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="font-mono font-semibold text-primary">{topUndoable.id}</span>
                    <TransactionTypeBadge type={topUndoable.type} />
                  </div>
                  <p className="font-medium text-slate-900">
                    {topUndoable.sku} — {topUndoable.productName}
                  </p>
                  <p className="text-muted-foreground tnum">
                    Số lượng: {formatNumber(topUndoable.quantity)} · Tồn:{" "}
                    {formatNumber(topUndoable.stockBefore)} → {formatNumber(topUndoable.stockAfter)}{" "}
                    · {formatVnd(topUndoable.totalAmount)}
                  </p>
                </div>
              ) : (
                <p className="mt-2 text-muted-foreground">Stack rỗng, không có giao dịch để Undo.</p>
              )}
            </div>
          </div>

          <Button
            className="mt-4 w-full gap-1.5"
            variant="outline"
            disabled={!topUndoable || undoMutation.isPending}
            onClick={() => { setUndoTarget(topUndoable); setConfirmUndoOpen(true); }}
          >
            <RotateCcw className="h-4 w-4" aria-hidden />
            Hoàn tác giao dịch {topUndoable ? topUndoable.id : ""}
          </Button>
        </section>
      </div>

      {/* Transaction History Table */}
      <section className="surface-card p-5">
        <div className="flex flex-wrap items-center gap-3">
          <h2 className="text-base font-semibold">Lịch sử giao dịch</h2>
          <Input
            value={filterSku}
            onChange={(e) => { setFilterSku(e.target.value); setHistoryPage(1); }}
            placeholder="Lọc theo SKU…"
            className="ml-auto max-w-[200px] font-mono text-xs"
          />
          <Select value={filterType} onValueChange={(v) => { setFilterType(v); setHistoryPage(1); }}>
            <SelectTrigger className="w-[140px]">
              <SelectValue placeholder="Loại" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all">Tất cả loại</SelectItem>
              <SelectItem value="IN">Nhập (IN)</SelectItem>
              <SelectItem value="OUT">Xuất (OUT)</SelectItem>
            </SelectContent>
          </Select>
          <Select value={filterStatus} onValueChange={(v) => { setFilterStatus(v); setHistoryPage(1); }}>
            <SelectTrigger className="w-[155px]">
              <SelectValue placeholder="Trạng thái" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all">Tất cả trạng thái</SelectItem>
              <SelectItem value="ACTIVE">Hiệu lực (ACTIVE)</SelectItem>
              <SelectItem value="UNDONE">Đã hoàn tác</SelectItem>
            </SelectContent>
          </Select>
        </div>

        {historyQuery.isPending ? (
          <LoadingBlock rows={6} className="mt-4" />
        ) : historyQuery.isError ? (
          <div className="mt-4">
            <ErrorState onRetry={() => historyQuery.refetch()} />
          </div>
        ) : historyQuery.data.items.length === 0 ? (
          <EmptyState
            title="Chưa có giao dịch phù hợp"
            description="Thử xóa bộ lọc hoặc tạo giao dịch nhập/xuất mới."
          />
        ) : (
          <div className="mt-4 overflow-x-auto rounded-md border border-border">
            <Table className="min-w-[920px]">
              <TableHeader>
                <TableRow>
                  <TableHead>Mã GD</TableHead>
                  <TableHead>SKU</TableHead>
                  <TableHead>Tên sản phẩm (snapshot)</TableHead>
                  <TableHead>Loại</TableHead>
                  <TableHead className="text-right">SL</TableHead>
                  <TableHead className="text-right">Đơn giá</TableHead>
                  <TableHead className="text-right">Tổng tiền</TableHead>
                  <TableHead className="text-right">Tồn trước → sau</TableHead>
                  <TableHead>Trạng thái</TableHead>
                  <TableHead>Thời gian</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {history.slice(offset, offset + 20).map((tx) => (
                  <TableRow key={tx.id} className={tx.status === "UNDONE" ? "opacity-60" : undefined}>
                    <TableCell className="font-mono text-xs">{tx.id}</TableCell>
                    <TableCell className="font-mono text-xs font-medium">{tx.sku}</TableCell>
                    <TableCell className="max-w-[200px] truncate text-xs">{tx.productName}</TableCell>
                    <TableCell>
                      <TransactionTypeBadge type={tx.type} />
                    </TableCell>
                    <TableCell className="text-right font-semibold tnum">
                      {tx.type === "IN" ? "+" : "-"}
                      {formatNumber(tx.quantity)}
                    </TableCell>
                    <TableCell className="text-right text-xs tnum">
                      {formatVnd(tx.unitPrice)}
                    </TableCell>
                    <TableCell className="text-right text-xs font-medium tnum">
                      {formatVnd(tx.totalAmount)}
                    </TableCell>
                    <TableCell className="text-right font-mono text-xs tnum">
                      {tx.stockBefore} → {tx.stockAfter}
                    </TableCell>
                    <TableCell>
                      <TransactionStatusBadge status={tx.status} />
                    </TableCell>
                    <TableCell className="text-sm text-muted-foreground">
                      {formatDateTime(tx.createdAt)}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        )}
        <Pagination from={history.length ? offset + 1 : 0} to={Math.min(offset + 20, history.length)} total={history.length} unit="giao dịch" page={visiblePage} pageCount={pageCount} onPrev={() => setHistoryPage(visiblePage - 1)} onNext={() => setHistoryPage(visiblePage + 1)} className="mt-4 border-t border-border pt-4" />
      </section>

      <AlertDialog open={confirmUndoOpen} onOpenChange={setConfirmUndoOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Xác nhận hoàn tác giao dịch gần nhất?</AlertDialogTitle>
            <AlertDialogDescription>
              Hoàn tác <strong className="font-mono">{undoTarget?.id}</strong> (
              {undoTarget?.type} {undoTarget?.quantity} × {undoTarget?.sku}) sẽ khôi phục tồn
              kho, cập nhật Min Heap, trừ khỏi doanh thu (nếu là OUT) và đánh dấu bản ghi là UNDONE.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Hủy</AlertDialogCancel>
            <AlertDialogAction
              onClick={() => undoMutation.mutate()}
              disabled={undoMutation.isPending}
            >
              {undoMutation.isPending ? "Đang hoàn tác…" : "Xác nhận hoàn tác"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
