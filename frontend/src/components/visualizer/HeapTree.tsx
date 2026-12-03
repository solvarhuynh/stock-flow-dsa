import type { HeapNodeView } from "@/core/types";
import { formatNumber } from "@/lib/format";

const SVG_WIDTH = 920;
const LEVEL_HEIGHT = 104;
const NODE_W = 106;
const NODE_H = 62;

function getNodePos(index: number) {
  const depth = Math.floor(Math.log2(index + 1));
  const levelStart = (1 << depth) - 1;
  const posInLevel = index - levelStart;
  const slots = 1 << depth;
  const x = ((posInLevel + 0.5) / slots) * SVG_WIDTH;
  const y = 44 + depth * LEVEL_HEIGHT;
  return { x, y, depth };
}

function getColors(status: string, isRoot: boolean) {
  if (isRoot) {
    return { fill: "#edf6fb", stroke: "#0878b8", badge: "#0878b8", text: "#0f172a" };
  }
  if (status === "out_of_stock") {
    return { fill: "#fef2f2", stroke: "#dc2626", badge: "#b91c1c", text: "#7f1d1d" };
  }
  if (status === "low_stock") {
    return { fill: "#fffbeb", stroke: "#d97706", badge: "#b45309", text: "#78350f" };
  }
  return { fill: "#ffffff", stroke: "#cbd5e1", badge: "#64748b", text: "#0f172a" };
}

export function HeapTree({
  nodes,
  highlight,
}: {
  nodes: HeapNodeView[];
  highlight?: string | null;
}) {
  const visible = nodes.slice(0, 15);
  if (visible.length === 0) {
    return (
      <div className="rounded-md border border-dashed border-border p-8 text-center text-sm text-muted-foreground">
        Min Heap hiện đang trống.
      </div>
    );
  }

  const maxDepth = Math.floor(Math.log2(visible.length));
  const svgHeight = 70 + maxDepth * LEVEL_HEIGHT + NODE_H / 2;

  return (
    <div className="overflow-x-auto rounded-md border border-border bg-white p-3">
      <svg
        viewBox={`0 0 ${SVG_WIDTH} ${svgHeight}`}
        className="mx-auto block h-auto min-w-[780px] w-full max-w-[960px]"
        role="img"
        aria-label="Sơ đồ cây nhị phân StockMinHeap"
      >
        {/* Parent -> Child edges */}
        {visible.map((node) => {
          if (node.index === 0) return null;
          const parentIdx = Math.floor((node.index - 1) / 2);
          if (parentIdx >= visible.length) return null;
          const p = getNodePos(parentIdx);
          const c = getNodePos(node.index);
          return (
            <line
              key={`edge-${parentIdx}-${node.index}`}
              x1={p.x}
              y1={p.y + NODE_H / 2}
              x2={c.x}
              y2={c.y - NODE_H / 2}
              stroke="#cbd5e1"
              strokeWidth="1.5"
            />
          );
        })}

        {/* Heap nodes */}
        {visible.map((node) => {
          const { x, y } = getNodePos(node.index);
          const isRoot = node.index === 0;
          const isHl = highlight === node.sku;
          const colors = getColors(node.status, isRoot);
          const shortSku = node.sku.length > 13 ? `${node.sku.slice(0, 12)}…` : node.sku;

          return (
            <g key={`${node.index}-${node.sku}`} transform={`translate(${x - NODE_W / 2}, ${y - NODE_H / 2})`}>
              <title>{`${node.sku} — ${node.name} | Tồn: ${node.stock} | Ngưỡng: ${node.reorderLevel}`}</title>
              <rect
                width={NODE_W}
                height={NODE_H}
                rx={8}
                fill={colors.fill}
                stroke={isHl ? "#0878b8" : colors.stroke}
                strokeWidth={isRoot || isHl ? 2.2 : 1.2}
              />
              <text
                x={NODE_W / 2}
                y={15}
                textAnchor="middle"
                fontSize="9"
                fontWeight="700"
                fill={colors.badge}
                fontFamily="IBM Plex Mono, monospace"
              >
                {isRoot ? "ROOT [0]" : `[${node.index}]`}
              </text>
              <text
                x={NODE_W / 2}
                y={32}
                textAnchor="middle"
                fontSize="12"
                fontWeight="700"
                fill={colors.text}
                fontFamily="Inter, sans-serif"
              >
                Tồn: {formatNumber(node.stock)}
              </text>
              <text
                x={NODE_W / 2}
                y={48}
                textAnchor="middle"
                fontSize="9"
                fill="#475569"
                fontFamily="IBM Plex Mono, monospace"
              >
                {shortSku}
              </text>
            </g>
          );
        })}
      </svg>
      <p className="mt-2 text-center text-[11px] text-muted-foreground">
        Hiển thị tối đa 15 nút đầu của cây nhị phân hoàn chỉnh (parent = ⌊(i−1)/2⌋, left = 2i+1,
        right = 2i+2). Di chuột vào nút để xem tên sản phẩm và ngưỡng cảnh báo.
      </p>
    </div>
  );
}
