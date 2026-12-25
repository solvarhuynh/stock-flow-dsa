import { useEffect, useLayoutEffect, useRef, useState } from "react";
import type { Box, Edge, Frame, Item, Meter, Pill, Slab, Tone } from "../algo/types";
import { useReducedMotion } from "./hooks";

const INK = "#10261f";
const FACE: Record<Tone, { front: string; top: string; side: string; hatch: string; text: string; stroke: string }> = {
  plain: { front: "#ffffff", top: "#f3f7f4", side: "#ffffff", hatch: "#1e6b55", text: INK, stroke: INK },
  steel: { front: "#dfeae4", top: "#eef4f0", side: "#dfeae4", hatch: "#1e6b55", text: INK, stroke: INK },
  active: { front: "#ffc629", top: "#ffe08a", side: "#ffc629", hatch: "#8a5b00", text: INK, stroke: INK },
  hit: { front: "#1e6b55", top: "#5fa38d", side: "#1e6b55", hatch: "#0e4234", text: "#ffffff", stroke: INK },
  bad: { front: "#c4392b", top: "#e58c81", side: "#c4392b", hatch: "#7f1d13", text: "#ffffff", stroke: INK },
  dim: { front: "#f7f9f8", top: "#fbfcfb", side: "#f7f9f8", hatch: "#c4d0ca", text: "#7c8f86", stroke: "#a9b9b1" },
  ghost: { front: "#eef2ef", top: "#eef2ef", side: "#eef2ef", hatch: "#d3dcd7", text: "#96a69e", stroke: "#b9c6bf" },
};
const TONES = Object.keys(FACE) as Tone[];

interface P { x: number; y: number; w: number; h: number; o: number }
const geo = (it: Item): P => ({ x: "x" in it ? it.x : 0, y: "y" in it ? it.y : 0, w: "w" in it ? it.w : 0, h: "h" in it ? it.h : 0, o: 1 });
const ease = (t: number) => (t < 0.5 ? 4 * t * t * t : 1 - (-2 * t + 2) ** 3 / 2);
const DUR = 620;

/** Giữ vị trí hiện tại của từng vật thể theo id và nội suy tới vị trí của khung hình mới. */
function useScene(frame: Frame, still: boolean) {
  const cur = useRef(new Map<string, P>());
  const ends = useRef(new Map<string, P>());
  const shown = useRef<Item[]>([]);
  const [, tick] = useState(0);
  useLayoutEffect(() => {
    const live = new Map(frame.items.map((i) => [i.id, i]));
    const leaving = shown.current.filter((i) => !live.has(i.id));
    const from = new Map<string, P>(); const to = new Map<string, P>(); const e0 = new Map<string, P>();
    for (const it of frame.items) {
      const target = geo(it); const was = cur.current.get(it.id);
      to.set(it.id, target);
      const spawn = "from" in it ? it.from : undefined;
      from.set(it.id, was ?? (spawn ? { ...target, x: spawn[0], y: spawn[1], o: 0.15 } : { ...target, y: target.y - (it.k === "box" ? 22 : 0), o: 0 }));
      if (it.k === "edge") { const p = ends.current.get(it.id); if (p) e0.set(it.id, { ...p }); }
    }
    for (const it of leaving) { const p = cur.current.get(it.id)!; from.set(it.id, p); to.set(it.id, { ...p, o: 0 }); }
    shown.current = [...leaving, ...frame.items];
    const apply = (ms: number) => {
      for (const it of shown.current) {
        const a = from.get(it.id)!, b = to.get(it.id)!; const delay = "delay" in it ? it.delay ?? 0 : 0;
        const raw = Math.min(1, Math.max(0, (ms - delay) / DUR)); const t = ease(raw);
        const lift = "lift" in it && it.lift && (a.x !== b.x || a.y !== b.y) ? it.lift * Math.sin(Math.PI * t) : 0;
        cur.current.set(it.id, { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t - lift, w: a.w + (b.w - a.w) * t, h: a.h + (b.h - a.h) * t, o: a.o + (b.o - a.o) * Math.min(1, t * 1.6) });
      }
      for (const it of shown.current) if (it.k === "edge") {
        const a = cur.current.get(it.a); if (!a) continue; const s = e0.get(it.id); const t = ease(Math.min(1, ms / DUR));
        ends.current.set(it.id, s ? { ...a, x: s.x + (a.x - s.x) * t, y: s.y + (a.y - s.y) * t } : a);
      }
    };
    const total = DUR + Math.max(0, ...frame.items.map((i) => ("delay" in i ? i.delay ?? 0 : 0)));
    const finish = () => { for (const it of leaving) { cur.current.delete(it.id); ends.current.delete(it.id); } shown.current = frame.items; };
    if (still) { apply(1e6); finish(); tick((n) => n + 1); return; }
    let raf = 0; const t0 = performance.now(); apply(0);
    const loop = (now: number) => { const ms = now - t0; apply(ms); if (ms >= total) finish(); else raf = requestAnimationFrame(loop); tick((n) => n + 1); };
    raf = requestAnimationFrame(loop);
    return () => cancelAnimationFrame(raf);
  }, [frame, still]);
  return { items: shown.current, cur: cur.current, ends: ends.current };
}

function BoxShape({ it, p }: { it: Box; p: P }) {
  const t = FACE[it.tone ?? "plain"]; const d = it.d ?? 20; const dy = d * 0.72; const x = p.x - p.w / 2, y = p.y - p.h / 2, x1 = x + p.w, y1 = y + p.h;
  const size = it.size ?? 24; const two = Boolean(it.sub); const cy = p.y + (two ? -p.h * 0.12 : 0) + size * 0.35;
  const sub = Math.min(22, Math.max(16, size * 0.64)); const dash = it.tone === "ghost" ? "5 5" : undefined;
  return (
    <g opacity={p.o} className="bx">
      <polygon points={`${x},${y} ${x + d},${y - dy} ${x1 + d},${y - dy} ${x1},${y}`} fill={t.top} stroke={t.stroke} strokeDasharray={dash} />
      <polygon points={`${x1},${y} ${x1 + d},${y - dy} ${x1 + d},${y1 - dy} ${x1},${y1}`} fill={`url(#h-${it.tone ?? "plain"})`} stroke={t.stroke} strokeDasharray={dash} />
      <rect x={x} y={y} width={p.w} height={p.h} fill={t.front} stroke={t.stroke} strokeDasharray={dash} />
      {p.w > 70 && p.h > 48 && it.tone !== "ghost" && <polygon className="tape" points={`${p.x - 9},${y} ${p.x - 9 + d},${y - dy} ${p.x + 9 + d},${y - dy} ${p.x + 9},${y}`} fill={t.stroke} opacity={0.16} stroke="none" />}
      <text x={p.x} y={cy} fontSize={size} fontWeight={750} textAnchor="middle" fill={t.text}>{it.label}</text>
      {two && <text x={p.x} y={y1 - p.h * 0.13} fontSize={sub} fontWeight={600} textAnchor="middle" fill={t.text} opacity={0.82}>{it.sub}</text>}
      {it.note && <Note x={x1 + d - 2} y={y - dy - 2} text={it.note} tone={it.noteTone ?? "plain"} />}
    </g>
  );
}
function Note({ x, y, text, tone }: { x: number; y: number; text: string; tone: "bad" | "ok" | "plain" }) {
  const w = Math.max(34, text.length * 12 + 16); const bg = tone === "bad" ? "#c4392b" : tone === "ok" ? "#10261f" : "#ffc629";
  return <g><rect x={x - w / 2} y={y - 17} width={w} height={32} rx={16} fill={bg} stroke="#fff" strokeWidth={2} /><text x={x} y={y + 6} fontSize={20} fontWeight={700} textAnchor="middle" fill={tone === "plain" ? INK : "#fff"}>{text}</text></g>;
}
const EDGE = { plain: "#5d7369", active: "#d98a00", hit: "#1e6b55", dim: "#c9d4ce", bad: "#c4392b" };

function EdgeShape({ it, cur, end }: { it: Edge; cur: Map<string, P>; end?: P }) {
  const a = end ?? cur.get(it.a), b = cur.get(it.b), me = cur.get(it.id); if (!a || !b || !me) return null;
  const c = EDGE[it.tone ?? "plain"]; const o = Math.min(me.o, a.o, b.o); const wide = it.tone === "active" ? 5 : 3;
  if (it.kind === "tree") return <line x1={a.x} y1={a.y} x2={b.x} y2={b.y} stroke={c} strokeWidth={wide} opacity={o} />;
  if (it.kind === "down") return <line x1={a.x} y1={a.y + a.h / 2} x2={b.x} y2={b.y - b.h / 2 - 22} stroke={c} strokeWidth={4} markerEnd={`url(#m-${it.tone ?? "plain"})`} opacity={o} />;
  if (it.kind === "ref") return <path d={`M${a.x},${a.y + a.h / 2} C${a.x},${a.y + 110} ${b.x},${b.y - 130} ${b.x},${b.y - b.h / 2 - 24}`} fill="none" stroke={c} strokeWidth={wide} markerEnd={`url(#m-${it.tone ?? "plain"})`} opacity={o} />;
  return <line x1={a.x + a.w / 2 + 16} y1={a.y - 6} x2={b.x - b.w / 2 - 8} y2={b.y - 6} stroke={c} strokeWidth={4} markerEnd={`url(#m-${it.tone ?? "plain"})`} opacity={o} />;
}
const SLAB = { plain: ["#ffffff", "#e4ece7", INK, INK], active: ["#ffc629", "#ffe59b", INK, INK], dim: ["#f3f6f4", "#f3f6f4", "#b9c6bf", "#96a69e"], bad: ["#c4392b", "#f0bcb5", INK, INK], pine: ["#1e6b55", "#bfdccf", INK, INK] };

function SlabShape({ it, p }: { it: Slab; p: P }) {
  const [front, top, stroke, ink] = SLAB[it.tone ?? "plain"]; const d = it.d ?? 0; const dy = d * 0.72; const thick = p.h > 30;
  const fs = it.labelSize ?? 22;
  return (
    <g opacity={p.o} className="bx">
      {d > 0 && <polygon points={`${p.x},${p.y} ${p.x + d},${p.y - dy} ${p.x + p.w + d},${p.y - dy} ${p.x + p.w},${p.y}`} fill={top} stroke={stroke} />}
      {d > 0 && <polygon points={`${p.x + p.w},${p.y} ${p.x + p.w + d},${p.y - dy} ${p.x + p.w + d},${p.y + p.h - dy} ${p.x + p.w},${p.y + p.h}`} fill={front} stroke={stroke} />}
      <rect x={p.x} y={p.y} width={p.w} height={p.h} fill={front} stroke={stroke} />
      {it.label !== undefined && (thick
        ? <text x={p.x + 18} y={p.y + p.h / 2 + fs * 0.35} fontSize={fs} fontWeight={650} fill={it.tone === "pine" || it.tone === "bad" ? "#fff" : ink}>{it.label}</text>
        : it.label.length > 2
          ? <text x={p.x + p.w / 2} y={p.y + p.h + fs + 6} fontSize={fs} fontWeight={700} textAnchor="middle" fill={ink}>{it.label}</text>
          : <text x={p.x - 9} y={p.y + p.h} fontSize={fs} fontWeight={750} textAnchor="end" fill={ink}>{it.label}</text>)}
    </g>
  );
}
const PILL = { ink: ["#10261f", "#fff"], tape: ["#ffc629", INK], pine: ["#1e6b55", "#fff"], bad: ["#c4392b", "#fff"], soft: ["#e4ece7", INK] };

function PillShape({ it, p }: { it: Pill; p: P }) {
  const s = it.size ?? 24; const w = it.text.length * s * 0.55 + s * 1.3; const h = s * 1.75; const [bg, fg] = PILL[it.tone ?? "ink"];
  const x = it.anchor === "start" ? p.x : it.anchor === "end" ? p.x - w : p.x - w / 2;
  const tip = it.point && p.y + (it.point[1] - it.y);
  return (
    <g opacity={p.o}>
      {it.point && <line x1={x + w} y1={p.y} x2={it.point[0] - 14} y2={tip} stroke={INK} strokeWidth={4} markerEnd="url(#m-ink)" />}
      <rect x={x} y={p.y - h / 2} width={w} height={h} rx={7} fill={bg} /><text x={x + w / 2} y={p.y + s * 0.35} fontSize={s} fontWeight={700} textAnchor="middle" fill={fg}>{it.text}</text>
    </g>
  );
}
function MeterShape({ it, p }: { it: Meter; p: P }) {
  const H = 120; const v = Math.min(1, it.value / it.max) * H; const lim = (it.limit / it.max) * H;
  return (
    <g opacity={p.o}>
      <text x={p.x} y={p.y - 14} fontSize={22} fontWeight={700} fill={INK}>Hệ số tải</text>
      <rect x={p.x} y={p.y} width={64} height={H} fill="#fff" stroke={INK} strokeWidth={2.5} />
      <rect className="fill" x={p.x + 2} width={60} y={p.y + H - v} height={v} fill={it.bad ? "#c4392b" : "#1e6b55"} />
      <line x1={p.x - 10} x2={p.x + 76} y1={p.y + H - lim} y2={p.y + H - lim} stroke={INK} strokeWidth={3} strokeDasharray="7 5" />
      <text x={p.x + 84} y={p.y + H - lim + 7} fontSize={22} fontWeight={600} fill={INK}>0,75</text>
      <text x={p.x} y={p.y + H + 32} fontSize={26} fontWeight={750} fill={it.bad ? "#a82a1d" : INK}>{it.text}</text>
    </g>
  );
}
const TXT = { ink: INK, sub: "#4d6259", pine: "#1e6b55", bad: "#a82a1d", light: "#ffffff" };

export function Defs() {
  return (
    <defs>
      {TONES.map((t) => <pattern key={t} id={`h-${t}`} width="8" height="8" patternUnits="userSpaceOnUse" patternTransform="rotate(35)"><rect width="8" height="8" fill={FACE[t].side} /><rect width="3.4" height="8" fill={FACE[t].hatch} /></pattern>)}
      {Object.entries({ ...EDGE, ink: INK }).map(([k, c]) => <marker key={k} id={`m-${k}`} viewBox="0 0 10 10" refX="3" refY="5" markerWidth="4.6" markerHeight="4.6" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill={c} /></marker>)}
    </defs>
  );
}

export function Stage({ frame, w = 960, h = 560, label }: { frame: Frame; w?: number; h?: number; label: string }) {
  const still = useReducedMotion();
  const { items, cur, ends } = useScene(frame, still);
  const [ready, setReady] = useState(false);
  useEffect(() => setReady(true), []);
  const sorted = [...items].sort((a, b) => (a.z ?? 0) - (b.z ?? 0));
  return (
    <svg className="stage" viewBox={`0 0 ${w} ${h}`} role="img" aria-label={label} data-ready={ready}>
      <Defs />
      {sorted.map((it) => {
        const p = cur.get(it.id); if (!p) return null;
        switch (it.k) {
          case "box": return <BoxShape key={it.id} it={it} p={p} />;
          case "edge": return <EdgeShape key={it.id} it={it} cur={cur} end={ends.get(it.id)} />;
          case "slab": return <SlabShape key={it.id} it={it} p={p} />;
          case "pill": return <PillShape key={it.id} it={it} p={p} />;
          case "meter": return <MeterShape key={it.id} it={it} p={p} />;
          case "zone": return <g key={it.id} opacity={p.o}><rect x={p.x} y={p.y} width={p.w} height={p.h} rx={6} fill="#ffffff" fillOpacity={it.tone === "plain" ? 0.35 : 0.95} stroke={it.tone === "plain" ? "#c9d6cf" : "#1e6b55"} strokeWidth={2} />{it.label && <text x={p.x + 16} y={p.y + 32} fontSize={22} fontWeight={700} fill={INK}>{it.label}</text>}</g>;
          case "text": return <text key={it.id} x={p.x} y={p.y} opacity={p.o} fontSize={it.size ?? 24} fontWeight={it.weight ?? 500} textAnchor={it.anchor ?? "start"} fill={TXT[it.tone ?? "ink"]} textDecoration={it.strike ? "line-through" : undefined}>{it.text}</text>;
        }
      })}
    </svg>
  );
}
