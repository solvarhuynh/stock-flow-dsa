import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Ctx, type KeyMap } from "./ui/context";
import { Backdrop } from "./ui/Backdrop";
import { Icon } from "./ui/Icon";
import { Overlay } from "./ui/Overlay";
import { useReducedMotion } from "./ui/hooks";
import { GROUPS, MAIN, pageLabel, SLIDES } from "./deck/slides";
import { hashOf, useDeck, type Pos } from "./deck/useDeck";
import { Notes } from "./deck/Notes";

type Panel = "overview" | "help" | null;
const isTall = () => window.innerWidth < 900 && window.innerHeight > window.innerWidth;

export function App() {
  const { pos, ref, go } = useDeck(); const still = useReducedMotion();
  const [shown, setShown] = useState(pos); const [phase, setPhase] = useState<"in" | "out">("in"); const [dir, setDir] = useState(1);
  const [panel, setPanel] = useState<Panel>(null); const [black, setBlack] = useState(false); const [notes, setNotes] = useState(false);
  const [tall, setTall] = useState(isTall); const [force, setForce] = useState(false); const [scale, setScale] = useState(1); const [full, setFull] = useState(false); const [msg, setMsg] = useState("");
  const read = tall && !force; const keys = useRef<KeyMap>({}); const main = useRef<HTMLElement>(null);

  // Chuyển slide: slide cũ mờ đi rồi mới gắn slide mới. Bấm liên tiếp thì chỉ dừng ở slide cuối cùng được chọn.
  useEffect(() => {
    if (pos.i === shown.i) { if (pos.part !== shown.part) setShown(pos); return; }
    if (still) { setShown(pos); return; }
    setDir(pos.i > shown.i ? 1 : -1); setPhase("out");
    const id = window.setTimeout(() => { setShown(pos); setPhase("in"); }, 200);
    return () => window.clearTimeout(id);
  }, [pos, shown, still]);
  const slide = SLIDES[shown.i];
  useEffect(() => { document.title = `${pageLabel(shown.i).split(" / ")[0]}. ${slide.title} | StockFlow`; if (read) window.scrollTo(0, 0); }, [shown.i, slide, read]);

  useEffect(() => {
    const fit = () => { setTall(isTall()); setScale(Math.min(window.innerWidth / 1920, window.innerHeight / 1080)); };
    fit(); window.addEventListener("resize", fit); const fs = () => setFull(Boolean(document.fullscreenElement)); document.addEventListener("fullscreenchange", fs);
    return () => { window.removeEventListener("resize", fit); document.removeEventListener("fullscreenchange", fs); };
  }, []);

  const next = useCallback(() => { const { i, part } = ref.current; if (part + 1 < SLIDES[i].parts) go(i, part + 1); else if (i !== MAIN - 1) go(i + 1); }, [go, ref]);
  const prev = useCallback(() => { const { i, part } = ref.current; if (part > 0) go(i, part - 1); else if (i > 0) go(i - 1, SLIDES[i - 1].parts - 1); }, [go, ref]);
  const skip = useCallback((d: 1 | -1) => { const { i } = ref.current; if (d > 0 && i === MAIN - 1) return; go(i + d); }, [go, ref]);
  const fullscreen = useCallback(async () => {
    try { if (document.fullscreenElement) await document.exitFullscreen(); else await document.documentElement.requestFullscreen(); }
    catch { setMsg("Trình duyệt không cho mở toàn màn hình. Hãy bấm F11."); window.setTimeout(() => setMsg(""), 3500); }
  }, []);

  // Cửa sổ người nói đồng bộ hai chiều qua BroadcastChannel, không cần mạng.
  const chan = useMemo(() => ("BroadcastChannel" in window ? new BroadcastChannel("stockflow-deck") : null), []);
  useEffect(() => { chan?.postMessage({ type: "state", pos }); }, [chan, pos]);
  useEffect(() => {
    if (!chan) return;
    chan.onmessage = (e: MessageEvent<{ type: string; pos?: Pos }>) => { if (e.data.type === "hello") chan.postMessage({ type: "state", pos: ref.current }); if (e.data.type === "next") next(); if (e.data.type === "prev") prev(); if (e.data.type === "go" && e.data.pos) go(e.data.pos.i, e.data.pos.part); };
  }, [chan, go, next, prev, ref]);
  const speaker = useCallback(() => { window.open(`${location.pathname}?speaker`, "stockflow-speaker", "width=980,height=720"); }, []);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.ctrlKey || e.metaKey || e.altKey) return;
      const t = e.target as HTMLElement; if (/^(INPUT|TEXTAREA|SELECT)$/.test(t.tagName) || t.isContentEditable) return;
      const k = e.key.length === 1 ? e.key.toLowerCase() : e.key;
      if (black) { if (["b", "Escape", " ", "ArrowRight", "ArrowLeft", "PageDown", "PageUp"].includes(k)) { e.preventDefault(); setBlack(false); } return; }
      if (document.querySelector(".ov")) return; // lớp phủ tự xử lý phím
      const s = SLIDES[ref.current.i]; const onButton = t.closest("button, a, video, [role=tab]");
      const run = (f?: () => void) => { if (f) { e.preventDefault(); f(); } };
      switch (k) {
        case "ArrowRight": return run(e.shiftKey ? () => skip(1) : next);
        case "ArrowLeft": return run(e.shiftKey ? () => skip(-1) : prev);
        case "PageDown": return run(next); case "PageUp": return run(prev);
        case " ": if (!onButton) run(e.shiftKey ? prev : next); return;
        case "Home": return run(() => go(0)); case "End": return run(() => go(MAIN - 1));
        case "ArrowUp": if (!read) run(keys.current.up); return;
        case "ArrowDown": if (!read) run(keys.current.down); return;
        case "p": return run(keys.current.play); case "r": return run(keys.current.replay); case "z": return run(keys.current.zoom);
        case "Escape": return run(keys.current.esc);
        case "o": return run(() => setPanel("overview")); case "f": return run(() => void fullscreen()); case "b": return run(() => setBlack(true));
        case "n": return run(() => setNotes((v) => !v)); case "s": return run(speaker); case "?": case "h": return run(() => setPanel("help"));
        default: if (/^[1-4]$/.test(k) && Number(k) <= s.parts && s.parts > 1) run(() => go(ref.current.i, Number(k) - 1));
      }
    };
    window.addEventListener("keydown", onKey); return () => window.removeEventListener("keydown", onKey);
  }, [black, fullscreen, go, next, prev, read, ref, skip, speaker]);

  // Vuốt ngang để chuyển, bỏ qua khi đang thao tác với video, sơ đồ cuộn hoặc đang chọn chữ.
  useEffect(() => {
    const el = main.current!; let x = 0, y = 0, ok = false;
    const down = (e: TouchEvent) => { ok = e.touches.length === 1 && !(e.target as HTMLElement).closest("[data-noswipe], button, a, video"); x = e.touches[0].clientX; y = e.touches[0].clientY; };
    const up = (e: TouchEvent) => { if (!ok || String(getSelection())) return; const dx = e.changedTouches[0].clientX - x, dy = e.changedTouches[0].clientY - y; if (Math.abs(dx) > 60 && Math.abs(dx) > Math.abs(dy) * 1.8) { if (dx < 0) next(); else prev(); } };
    el.addEventListener("touchstart", down, { passive: true }); el.addEventListener("touchend", up, { passive: true });
    return () => { el.removeEventListener("touchstart", down); el.removeEventListener("touchend", up); };
  }, [next, prev]);

  const ctx = useMemo(() => ({ part: shown.part, setPart: (p: number) => go(ref.current.i, p), read, keys }), [shown.part, go, ref, read]);
  const atStart = pos.i === 0 && pos.part === 0; const atEnd = (pos.i === MAIN - 1 || pos.i === SLIDES.length - 1) && pos.part === SLIDES[pos.i].parts - 1;
  const pct = pos.i < MAIN ? (pos.i + (pos.part + 1) / SLIDES[pos.i].parts) / MAIN : 1;
  return (
    <div className="app" data-mode={read ? "read" : "stage"} data-theme={slide.theme} data-slide={slide.id}>
      <main ref={main} className="canvas" style={read ? undefined : { transform: `translate(-50%, -50%) scale(${scale})` }}>
        {!read && <Backdrop i={pos.i} n={SLIDES.length} />}
        <header className="top">
          <button className="brand" onClick={() => go(0)} aria-label="Về trang bìa"><img src="hcmute-logo.webp" alt="" width={44} height={53} /><span>StockFlow</span></button>
          <nav aria-label="Nhóm nội dung">{GROUPS.map((g) => { const on = slide.group === g.id; return <button key={g.id} aria-current={on ? "true" : undefined} onClick={() => go(SLIDES.findIndex((s) => s.group === g.id))}>{g.name}</button>; })}</nav>
          <button className="toc" onClick={() => setPanel("overview")}><Icon n="grid" s={20} />Mục lục</button>
        </header>
        <section key={slide.id} className="slide" data-phase={phase} data-dir={dir} aria-label={`${pageLabel(shown.i)}. ${slide.title}`}><Ctx.Provider value={ctx}>{slide.render()}</Ctx.Provider></section>
        <footer className="bottom">
          <p>StockFlow <span>Nhóm 10</span></p>
          <div className="ctl">
            <button onClick={prev} disabled={atStart} aria-label="Trước"><Icon n="prev" /></button><button onClick={next} disabled={atEnd} aria-label="Sau"><Icon n="next" /></button>
            <button onClick={() => setPanel("overview")} aria-label="Tổng quan" title="O"><Icon n="grid" /></button>
            {tall ? <button onClick={() => setForce(!force)} aria-label={force ? "Chế độ đọc" : "Sân khấu 16:9"}><Icon n="stage" /></button> : <button onClick={() => void fullscreen()} aria-label={full ? "Thoát toàn màn hình" : "Toàn màn hình"} title="F"><Icon n="full" /></button>}
            <button onClick={() => setNotes(!notes)} aria-pressed={notes} aria-label="Ghi chú" title="N"><Icon n="notes" /></button><button onClick={() => setBlack(true)} aria-label="Màn đen" title="B" className="opt"><Icon n="black" /></button><button onClick={() => setPanel("help")} aria-label="Phím tắt" title="H" className="opt"><Icon n="help" /></button>
          </div>
          <p className="page" aria-live="polite">{pageLabel(shown.i)}</p>
          <i className="prog" style={{ transform: `scaleX(${pct})` }} />
        </footer>
        {notes && <Notes i={shown.i} onClose={() => setNotes(false)} onSpeaker={speaker} />}
      </main>
      {msg && <p className="toast" role="status">{msg}</p>}
      {black && <button className="black" onClick={() => setBlack(false)} aria-label="Tắt màn đen" autoFocus><span>Bấm B hoặc Esc để trở lại</span></button>}
      {panel === "overview" && <Overlay label="Tổng quan slide" onClose={() => setPanel(null)} kind="ov-grid">
        <h2>Tổng quan</h2><ol className="grid">{SLIDES.map((s, i) => <li key={s.id} data-ap={i === MAIN || undefined}><button data-focus={i === pos.i ? "" : undefined} aria-current={i === pos.i ? "page" : undefined} onClick={() => { setPanel(null); go(i); }}><img src={`thumbs/${s.id}.webp`} alt="" loading="lazy" width={320} height={180} /><span><i>{i < MAIN ? String(i + 1).padStart(2, "0") : s.id.toUpperCase()}</i>{s.title}</span></button></li>)}</ol></Overlay>}
      {panel === "help" && <Overlay label="Phím tắt" onClose={() => setPanel(null)} kind="ov-help"><h2>Phím tắt</h2><dl className="keys">{KEYS.map(([k, d]) => <div key={d}><dt>{k.map((x) => <kbd key={x}>{x}</kbd>)}</dt><dd>{d}</dd></div>)}</dl></Overlay>}
      <a className="sr" href={hashOf(pos)}>Liên kết tới slide này</a>
    </div>
  );
}
const KEYS: [string[], string][] = [
  [["→", "PgDn", "Space"], "Phần tiếp theo, hết phần thì sang slide sau"], [["←", "PgUp"], "Quay lại"], [["Shift →", "Shift ←"], "Nhảy hẳn sang slide sau, trước"], [["Home", "End"], "Slide đầu, slide cuối"],
  [["1", "4"], "Chọn phần hoặc mốc demo"], [["↑", "↓"], "Lùi, tới từng bước của mô hình. Với video là 3 giây"], [["P"], "Phát hoặc tạm dừng"], [["R"], "Chạy lại"], [["Z"], "Phóng lớn mã nguồn hoặc video"],
  [["O"], "Tổng quan các slide"], [["F"], "Toàn màn hình"], [["B"], "Màn đen"], [["N"], "Ghi chú trên màn hình này"], [["S"], "Mở cửa sổ người nói"], [["Esc"], "Đóng lớp phủ"],
];
