import { useEffect, useRef, useState, useSyncExternalStore } from "react";

const mq = () => window.matchMedia("(prefers-reduced-motion: reduce)");
export function useReducedMotion(): boolean {
  return useSyncExternalStore((cb) => { const m = mq(); m.addEventListener("change", cb); return () => m.removeEventListener("change", cb); }, () => mq().matches);
}

/** Đồng hồ phát từng bước: tự chạy một lượt, dừng ở cuối, dừng khi tab ẩn. */
export function usePlayer(durations: number[], auto: boolean) {
  const [step, setStep] = useState(0);
  const [playing, setPlaying] = useState(auto);
  const last = durations.length - 1;
  const ref = useRef(durations); ref.current = durations;
  useEffect(() => {
    if (!playing) return;
    if (step >= last) { setPlaying(false); return; }
    let id = 0;
    const arm = () => { window.clearTimeout(id); if (!document.hidden) id = window.setTimeout(() => setStep((s) => Math.min(last, s + 1)), ref.current[step]); };
    arm(); document.addEventListener("visibilitychange", arm);
    return () => { window.clearTimeout(id); document.removeEventListener("visibilitychange", arm); };
  }, [playing, step, last]);
  return {
    step, playing, last,
    go: (s: number) => { setPlaying(false); setStep(Math.min(last, Math.max(0, s))); },
    toggle: () => { if (!playing && step >= last) setStep(0); setPlaying(!playing); },
    replay: () => { setStep(0); setPlaying(true); },
  };
}
export type Player = ReturnType<typeof usePlayer>;
