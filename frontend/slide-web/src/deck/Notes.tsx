import { useEffect, useMemo, useState } from "react";
import { Icon } from "../ui/Icon";
import { MAIN, pageLabel, SLIDES } from "./slides";
import type { Pos } from "./useDeck";

const mmss = (s: number) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
function Body({ i }: { i: number }) {
  const s = SLIDES[i];
  return <><p className="nt-meta">Gợi ý người nói: <b>{s.speaker}</b>{s.secs > 0 && <>. Khoảng <b>{s.secs} giây</b></>}</p><ul>{s.notes.map((n) => <li key={n}>{n}</li>)}</ul>
    {s.qa && <><h3>Câu hỏi có thể gặp</h3><dl>{s.qa.map(([q, a]) => <div key={q}><dt>{q}</dt><dd>{a}</dd></div>)}</dl></>}<p className="nt-src">Nguồn: {s.source}</p></>;
}
export function Notes({ i, onClose, onSpeaker }: { i: number; onClose: () => void; onSpeaker: () => void }) {
  return <aside className="notes" aria-label="Ghi chú thuyết trình"><header><h2>Ghi chú</h2><button onClick={onSpeaker}>Mở cửa sổ riêng <Icon n="out" s={18} /></button><button onClick={onClose} aria-label="Đóng ghi chú"><Icon n="close" s={20} /></button></header><Body i={i} /></aside>;
}
/** Cửa sổ dành cho người nói: ghi chú, đồng hồ, slide kế tiếp. Chỉ hiện trên màn hình của người trình bày. */
export function Speaker() {
  const chan = useMemo(() => ("BroadcastChannel" in window ? new BroadcastChannel("stockflow-deck") : null), []);
  const [pos, setPos] = useState<Pos>({ i: 0, part: 0 }); const [t, setT] = useState(0); const [run, setRun] = useState(false);
  useEffect(() => { document.title = "Người nói | StockFlow"; if (!chan) return; chan.onmessage = (e: MessageEvent<{ type: string; pos?: Pos }>) => { if (e.data.type === "state" && e.data.pos) setPos(e.data.pos); }; chan.postMessage({ type: "hello" }); }, [chan]);
  useEffect(() => { if (!run) return; const id = window.setInterval(() => setT((v) => v + 1), 1000); return () => window.clearInterval(id); }, [run]);
  useEffect(() => { const k = (e: KeyboardEvent) => { if (e.ctrlKey || e.metaKey || e.altKey) return; if (["ArrowRight", "PageDown"].includes(e.key)) { e.preventDefault(); chan?.postMessage({ type: "next" }); } if (["ArrowLeft", "PageUp"].includes(e.key)) { e.preventDefault(); chan?.postMessage({ type: "prev" }); } }; window.addEventListener("keydown", k); return () => window.removeEventListener("keydown", k); }, [chan]);
  const s = SLIDES[pos.i]; const due = SLIDES.slice(0, pos.i + 1).reduce((a, x) => a + x.secs, 0); const nx = pos.i === MAIN - 1 ? undefined : SLIDES[pos.i + 1];
  return (
    <div className="speaker">
      <header><p>{pageLabel(pos.i)}{s.parts > 1 && `, phần ${pos.part + 1} trên ${s.parts}`}</p><p className="clock" data-late={t > due + 20 || undefined}>{mmss(t)}<span>nên xong slide này lúc {mmss(due)}</span></p>
        <button onClick={() => setRun(!run)}>{run ? "Dừng đồng hồ" : "Chạy đồng hồ"}</button><button onClick={() => { setT(0); setRun(false); }}>Đặt lại</button></header>
      <h1>{s.title}</h1><Body i={pos.i} />
      <footer><button onClick={() => chan?.postMessage({ type: "prev" })}>Trước</button><button onClick={() => chan?.postMessage({ type: "next" })}>Sau</button><p>{nx ? <>Kế tiếp: <b>{nx.title}</b></> : "Hết phần chính"}</p></footer>
    </div>
  );
}
