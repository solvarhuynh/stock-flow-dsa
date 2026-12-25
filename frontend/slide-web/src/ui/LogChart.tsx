import { useState } from "react";

export interface Series { name: string; color: string; vals: number[]; own?: boolean }
const vi = (v: number) => v.toLocaleString("vi-VN", { maximumFractionDigits: 3 });
const W = 1080, H = 600, L = 128, R = 250, T = 26, B = 76;

/** Biểu đồ đường, cả hai trục theo thang logarit. Có nhãn trực tiếp, chú giải khi rê chuột và bảng số liệu. */
export function LogChart({ xs, series, lo, hi, caption }: { xs: number[]; series: Series[]; lo: number; hi: number; caption: string }) {
  const [at, setAt] = useState<number | null>(null); const [table, setTable] = useState(false);
  const lx = Math.log10, x = (v: number) => L + ((lx(v) - lx(xs[0])) / (lx(xs[xs.length - 1]) - lx(xs[0]))) * (W - L - R);
  const y = (v: number) => T + (1 - (lx(v) - lo) / (hi - lo)) * (H - T - B);
  const ends = series.map((s) => ({ s, y: y(s.vals[s.vals.length - 1]) })).sort((a, b) => a.y - b.y);
  for (let i = 1; i < ends.length; i++) if (ends[i].y - ends[i - 1].y < 62) ends[i].y = ends[i - 1].y + 62;
  return (
    <figure className="chart">
      {table ? (
        <table className="data"><caption>{caption}. Đơn vị: micro giây.</caption><thead><tr><th scope="col">Số sản phẩm</th>{series.map((s) => <th scope="col" key={s.name}>{s.name}</th>)}</tr></thead>
          <tbody>{xs.map((n, i) => <tr key={n}><th scope="row">{vi(n)}</th>{series.map((s) => <td key={s.name}>{vi(s.vals[i])}</td>)}</tr>)}</tbody></table>
      ) : (
        <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label={`${caption}. ${series.map((s) => `${s.name}: ${s.vals.map(vi).join(", ")} micro giây`).join(". ")}`} onMouseLeave={() => setAt(null)}>
          {Array.from({ length: hi - lo + 1 }, (_, i) => lo + i).map((e) => <g key={e}><line x1={L} x2={W - R} y1={y(10 ** e)} y2={y(10 ** e)} className="grid" /><text x={L - 16} y={y(10 ** e) + 8} textAnchor="end" className="tick">{vi(10 ** e)}</text></g>)}
          {xs.map((n) => <text key={n} x={x(n)} y={H - B + 38} textAnchor="middle" className="tick">{vi(n)}</text>)}
          <text x={(L + W - R) / 2} y={H - 4} textAnchor="middle" className="axis">Số sản phẩm n</text>
          <text transform={`translate(24 ${(H - B + T) / 2}) rotate(-90)`} textAnchor="middle" className="axis">Thời gian, µs</text>
          {at !== null && <line x1={x(xs[at])} x2={x(xs[at])} y1={T} y2={H - B} className="cross" />}
          {series.map((s, k) => (
            <g key={s.name}>
              <polyline className="ln-draw" pathLength={1} style={{ animationDelay: `${0.25 + k * 0.2}s` }} points={xs.map((n, i) => `${x(n)},${y(s.vals[i])}`).join(" ")} fill="none" stroke={s.color} strokeWidth={s.own ? 6 : 4} strokeLinejoin="round" strokeLinecap="round" />
              {xs.map((n, i) => <circle key={n} cx={x(n)} cy={y(s.vals[i])} r={at === i ? 11 : 8} fill={s.color} stroke="#fff" strokeWidth={3} />)}
            </g>
          ))}
          {ends.map(({ s, y: yy }) => <g key={s.name}><rect x={W - R + 22} y={yy - 21} width={14} height={14} rx={3} fill={s.color} /><text x={W - R + 44} y={yy - 8} className="end-n">{s.name}</text><text x={W - R + 44} y={yy + 20} className="end-v">{vi(s.vals[s.vals.length - 1])} µs</text></g>)}
          {xs.map((n, i) => <rect key={n} x={x(n) - 85} y={T} width={170} height={H - T - B} fill="transparent" onMouseEnter={() => setAt(i)} />)}
          {at !== null && (() => { const bw = 300, bh = 46 + series.length * 32; const bx = Math.min(W - bw - 6, Math.max(L, x(xs[at]) + 18)); return (
            <g pointerEvents="none"><rect x={bx} y={T + 8} width={bw} height={bh} rx={6} fill="#10261f" /><text x={bx + 16} y={T + 38} className="tip-h">n = {vi(xs[at])}</text>
              {series.map((s, k) => <g key={s.name}><rect x={bx + 16} y={T + 56 + k * 32} width={14} height={14} rx={3} fill={s.color} stroke="#fff" /><text x={bx + 40} y={T + 69 + k * 32} className="tip">{s.name}</text><text x={bx + bw - 14} y={T + 69 + k * 32} textAnchor="end" className="tip">{vi(s.vals[at])}</text></g>)}</g>); })()}
        </svg>
      )}
      <figcaption><span>{caption}. Hai trục theo thang logarit.</span><button onClick={() => setTable(!table)}>{table ? "Xem biểu đồ" : "Xem bảng số"}</button></figcaption>
    </figure>
  );
}
