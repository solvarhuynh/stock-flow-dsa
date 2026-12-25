import type { Frame } from "../algo/types";
import type { Player } from "./hooks";
import { Icon } from "./Icon";

/** Giữ mã hàng như SF-LAMP trên cùng một dòng. */
const keep = (s: string) => s.split(/(SF-\w+)/).map((t, i) => (i % 2 ? <span key={i} style={{ whiteSpace: "nowrap" }}>{t}</span> : t));

/** Lời giải thích của bước đang chạy và thanh điều khiển từng bước. */
export function Steps({ frames, player, read }: { frames: Frame[]; player: Player; read: boolean }) {
  const { step, last, playing } = player;
  return (
    <div className="steps">
      <p className="say" aria-live={playing ? "off" : "polite"}>{keep(frames[step].say)}</p>
      <div className="bar">
        <button onClick={player.toggle} aria-label={playing ? "Tạm dừng" : "Phát"} title="P"><Icon n={playing ? "pause" : step >= last ? "replay" : "play"} s={24} /></button>
        <button onClick={() => player.go(step - 1)} disabled={step === 0} aria-label="Lùi một bước" title="Phím mũi tên lên"><Icon n="prev" s={24} /></button>
        <div className="dots" role="group" aria-label="Các bước">
          {frames.map((_, i) => <button key={i} onClick={() => player.go(i)} data-state={i === step ? "on" : i < step ? "done" : "todo"} aria-label={`Bước ${i + 1}`} aria-current={i === step ? "step" : undefined} />)}
        </div>
        <button onClick={() => player.go(step + 1)} disabled={step === last} aria-label="Tới một bước" title="Phím mũi tên xuống"><Icon n="next" s={24} /></button>
        <span className="count">{step + 1} / {last + 1}</span>
      </div>
      {read && <ol className="all">{frames.map((f, i) => <li key={i}><button data-on={i === step} onClick={() => player.go(i)}>{f.say}</button></li>)}</ol>}
    </div>
  );
}
