import { useCallback, useEffect, useRef, useState } from "react";
import { SLIDES } from "./slides";

export interface Pos { i: number; part: number }
export const hashOf = ({ i, part }: Pos) => `#slides/${SLIDES[i].id}${part > 0 ? `/${part + 1}` : ""}`;
/** Đọc #slides/5 hoặc #slides/5/2. Hash sai thì trả null. */
export function parse(hash: string): Pos | null {
  const m = /^#slides\/(p?\d+)(?:\/(\d+))?$/i.exec(hash); if (!m) return null;
  const i = SLIDES.findIndex((s) => s.id === m[1].toLowerCase()); if (i < 0) return null;
  return { i, part: Math.min(SLIDES[i].parts, Math.max(1, Number(m[2] ?? 1))) - 1 };
}
/** Đổi slide thì thêm một mục lịch sử, đổi phần trong slide thì thay tại chỗ, nên Back quay về slide trước. */
export function useDeck() {
  const [pos, setPos] = useState<Pos>(() => parse(location.hash) ?? { i: 0, part: 0 });
  const ref = useRef(pos); ref.current = pos;
  useEffect(() => {
    if (location.hash !== hashOf(ref.current)) history.replaceState(null, "", hashOf(ref.current));
    const sync = () => { const p = parse(location.hash); if (p) { ref.current = p; setPos(p); } else history.replaceState(null, "", hashOf(ref.current)); };
    window.addEventListener("popstate", sync); window.addEventListener("hashchange", sync);
    return () => { window.removeEventListener("popstate", sync); window.removeEventListener("hashchange", sync); };
  }, []);
  const go = useCallback((i: number, part = 0) => {
    const n = { i: Math.min(SLIDES.length - 1, Math.max(0, i)), part }; const c = ref.current;
    if (n.i === c.i && n.part === c.part) return;
    if (n.i === c.i) history.replaceState(null, "", hashOf(n)); else history.pushState(null, "", hashOf(n));
    ref.current = n; setPos(n);
  }, []);
  return { pos, ref, go };
}
