import {
  ArrowDownLeft,
  ArrowUpRight,
  CheckCircle2,
  CircleSlash,
  RotateCcw,
  TriangleAlert,
} from "lucide-react";
import type { StockStatus, TransactionStatus, TransactionType } from "@/core/types";
import { statusLabel, txStatusLabel, txTypeLabel } from "@/lib/format";
import { cn } from "@/lib/utils";

export function StockStatusBadge({ status }: { status: StockStatus }) {
  const map = {
    in_stock: {
      cls: "border-emerald-200 bg-emerald-50 text-emerald-800",
      Icon: CheckCircle2,
    },
    low_stock: {
      cls: "border-amber-300 bg-amber-50 text-amber-800",
      Icon: TriangleAlert,
    },
    out_of_stock: {
      cls: "border-red-200 bg-red-50 text-red-700",
      Icon: CircleSlash,
    },
  } as const;
  const { cls, Icon } = map[status];
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold",
        cls,
      )}
    >
      <Icon className="h-3.5 w-3.5" aria-hidden />
      {statusLabel[status]}
    </span>
  );
}

export function TransactionTypeBadge({ type }: { type: TransactionType }) {
  const isIn = type === "IN";
  const Icon = isIn ? ArrowDownLeft : ArrowUpRight;
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold",
        isIn
          ? "border-emerald-200 bg-emerald-50 text-emerald-700"
          : "border-primary/20 bg-primary/10 text-primary",
      )}
    >
      <Icon className="h-3.5 w-3.5" aria-hidden />
      {txTypeLabel[type]}
    </span>
  );
}

export function TransactionStatusBadge({ status }: { status: TransactionStatus }) {
  const isUndone = status === "UNDONE";
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold",
        isUndone
          ? "border-slate-300 bg-slate-100 text-slate-600 line-through"
          : "border-emerald-200 bg-emerald-50 text-emerald-700",
      )}
    >
      {isUndone ? <RotateCcw className="h-3 w-3" aria-hidden /> : <CheckCircle2 className="h-3 w-3" aria-hidden />}
      {txStatusLabel[status]}
    </span>
  );
}

export function ComplexityChip({ children }: { children: React.ReactNode }) {
  return (
    <span className="inline-flex items-center rounded-md border border-slate-200 bg-slate-50 px-2 py-0.5 font-mono text-[11px] font-medium text-slate-600 tnum">
      {children}
    </span>
  );
}
