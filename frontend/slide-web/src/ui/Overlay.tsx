import { useEffect, useRef, type ReactNode } from "react";
import { createPortal } from "react-dom";
import { Icon } from "./Icon";

/** Lớp phủ: giữ tiêu điểm bên trong, Esc để đóng, trả tiêu điểm về nơi đã mở. */
export function Overlay({ label, onClose, children, kind = "" }: { label: string; onClose: () => void; children: ReactNode; kind?: string }) {
  const box = useRef<HTMLDivElement>(null); const close = useRef(onClose); close.current = onClose;
  useEffect(() => {
    const back = document.activeElement as HTMLElement | null; const el = box.current!;
    (el.querySelector<HTMLElement>("[data-focus]") ?? el.querySelector<HTMLElement>("button, a[href]"))?.focus();
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") { e.preventDefault(); e.stopPropagation(); close.current(); return; }
      if (e.key !== "Tab") return;
      const f = [...el.querySelectorAll<HTMLElement>("button:not([disabled]), a[href], video, [tabindex='0']")]; if (!f.length) return;
      const a = f[0], z = f[f.length - 1];
      if (e.shiftKey && document.activeElement === a) { e.preventDefault(); z.focus(); } else if (!e.shiftKey && document.activeElement === z) { e.preventDefault(); a.focus(); }
    };
    document.addEventListener("keydown", onKey, true);
    return () => { document.removeEventListener("keydown", onKey, true); if (back?.isConnected) back.focus({ preventScroll: true }); };
  }, []);
  return createPortal(
    <div className={`ov ${kind}`} role="dialog" aria-modal="true" aria-label={label} ref={box} onClick={(e) => { if (e.target === e.currentTarget) close.current(); }}>
      <button className="ov-x" onClick={() => close.current()} aria-label="Đóng"><Icon n="close" s={28} /></button>
      {children}
    </div>, document.body);
}
