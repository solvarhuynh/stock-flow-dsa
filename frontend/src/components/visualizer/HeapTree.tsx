import type { HeapNodeView } from "@/core/types";
import { formatNumber } from "@/lib/format";
import { cn } from "@/lib/utils";

const toneByStatus: Record<string, string> = {
  out_of_stock: "border-red-300 bg-red-50",
  low_stock: "border-amber-300 bg-amber-50",
  in_stock: "border-border bg-card",
};

export function HeapTree({
  nodes,
  highlight,
}: {
  nodes: HeapNodeView[];
  highlight?: string | null;
}) {
  const levels: HeapNodeView[][] = [];
  let start = 0;
  let size = 1;
  while (start < nodes.length) {
    levels.push(nodes.slice(start, start + size));
    start += size;
    size *= 2;
  }

  return (
    <div className="overflow-x-auto rounded-md border border-border bg-white p-4">
      <div className="min-w-[640px] space-y-6">
        {levels.map((level, li) => (
          <div key={li} className="flex items-start justify-center gap-3">
            {level.map((node) => (
              <div
                key={`${node.index}-${node.sku}`}
                className={cn(
                  "min-w-[136px] max-w-[160px] rounded-md border px-3 py-2 text-center transition-colors",
                  toneByStatus[node.status] ?? "border-border bg-card",
                  node.index === 0 && "ring-2 ring-primary ring-offset-2 ring-offset-background",
                  highlight === node.sku && "border-primary bg-primary/15",
                )}
              >
                {node.index === 0 ? (
                  <p className="text-[10px] font-bold tracking-wider text-primary uppercase">
                    Root · Tồn thấp nhất
                  </p>
                ) : (
                  <p className="text-[10px] text-muted-foreground tnum">index [{node.index}]</p>
                )}
                <p className="truncate font-mono text-xs font-semibold tnum" title={node.sku}>
                  {node.sku}
                </p>
                <p className="text-xs font-semibold text-slate-900 tnum">
                  Tồn: {formatNumber(node.stock)}
                </p>
                <p className="truncate text-[10px] text-muted-foreground" title={node.name}>
                  Ngưỡng: {formatNumber(node.reorderLevel)}
                </p>
              </div>
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
