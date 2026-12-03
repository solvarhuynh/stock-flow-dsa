import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/basic";
import { formatNumber } from "@/lib/format";

export function Pagination({
  from,
  to,
  total,
  unit,
  page,
  pageCount,
  onPrev,
  onNext,
  className = "border-t border-border p-4",
}: {
  from: number;
  to: number;
  total: number;
  unit: string;
  page: number;
  pageCount: number;
  onPrev: () => void;
  onNext: () => void;
  className?: string;
}) {
  return (
    <div
      className={`flex flex-wrap items-center justify-between gap-3 text-sm ${className}`}
    >
      <p className="text-muted-foreground tnum">
        Hiển thị {formatNumber(from)}–{formatNumber(to)} / {formatNumber(total)} {unit}
      </p>
      <div className="flex items-center gap-2">
        <Button variant="outline" size="sm" onClick={onPrev} disabled={page <= 1}>
          <ChevronLeft className="size-4" aria-hidden /> Trước
        </Button>
        <span className="text-sm text-muted-foreground tnum">
          Trang {formatNumber(page)}/{formatNumber(pageCount)}
        </span>
        <Button variant="outline" size="sm" onClick={onNext} disabled={page >= pageCount}>
          Sau <ChevronRight className="size-4" aria-hidden />
        </Button>
      </div>
    </div>
  );
}
