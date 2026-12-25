import { createContext, useContext, useEffect, useRef } from "react";

export type KeyMap = Partial<Record<"up" | "down" | "play" | "replay" | "zoom" | "esc", () => void>>;
export interface SlideCtx { part: number; setPart: (p: number) => void; read: boolean; keys: React.RefObject<KeyMap> }
export const Ctx = createContext<SlideCtx | null>(null);
export function useSlide(): SlideCtx { const c = useContext(Ctx); if (!c) throw new Error("Thiếu ngữ cảnh slide"); return c; }

/** Slide đang mở tự đăng ký phím riêng; rời slide thì gỡ. */
export function useKeys(map: KeyMap) {
  const { keys } = useSlide(); const latest = useRef(map); latest.current = map;
  useEffect(() => {
    const k: KeyMap = { up: () => latest.current.up?.(), down: () => latest.current.down?.(), play: () => latest.current.play?.(), replay: () => latest.current.replay?.(), zoom: () => latest.current.zoom?.(), get esc() { return latest.current.esc; } };
    keys.current = k; return () => { if (keys.current === k) keys.current = {}; };
  }, [keys]);
}
