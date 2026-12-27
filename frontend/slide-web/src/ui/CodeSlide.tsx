import { useMemo, useState } from "react";
import type { Frame } from "../algo/types";
import { CodePanel, type CodeId } from "./CodePanel";
import { useKeys, useSlide } from "./context";
import { usePlayer, useReducedMotion } from "./hooks";
import { Icon } from "./Icon";
import { Overlay } from "./Overlay";
import { Stage } from "./Stage";
import { Steps } from "./Steps";
import { Title } from "./Title";

export interface CodePart { title: string; cost: string; code?: CodeId; frames?: () => Frame[]; body?: React.ReactNode }
interface Props { title: [string, string]; who?: string; id?: string; parts: CodePart[] }

/** Khung chung cho slide giải thích mã: tab phần, mã nguồn bên trái, mô hình chạy đồng bộ bên phải. */
export function CodeSlide({ title, who, id, parts }: Props) {
  const { part, setPart, read } = useSlide(); const p = parts[part] ?? parts[0];
  return (
    <div className="cs">
      <header className="cs-head">
        <Title a={title[0]} b={title[1]} />
        {!read && <p className="cost" data-in="2">{p.cost}</p>}
        {who && <p className="who" data-in="2"><b>{who}</b>{id && <span>{id}</span>}</p>}
      </header>
      {parts.length > 1 && (
        <div className="tabs" role="tablist" data-in="2">
          {parts.map((x, i) => <button key={x.title} role="tab" aria-selected={i === part} onClick={() => setPart(i)}><i>{i + 1}</i>{x.title}</button>)}
          {read && <span className="cost">{p.cost}</span>}
        </div>
      )}
      {parts.length === 1 && read && <p className="cost solo" data-in="2">{p.cost}</p>}
      {p.frames && p.code ? <Runner key={part} part={p} /> : <div className="cs-body wide" key={part} data-in="3">{p.body}</div>}
    </div>
  );
}

function Runner({ part }: { part: CodePart }) {
  const { read } = useSlide(); const still = useReducedMotion();
  const frames = useMemo(() => part.frames!(), [part]);
  const player = usePlayer(frames.map((f) => f.dur ?? 2200), !still && !read);
  const [zoom, setZoom] = useState(false); const f = frames[player.step];
  useKeys({ up: () => player.go(player.step - 1), down: () => player.go(player.step + 1), play: player.toggle, replay: player.replay, zoom: () => setZoom((z) => !z) });
  return (
    <div className="cs-body">
      <div className="cs-code" data-in="3">
        <CodePanel id={part.code!} lines={f.lines} />
        <button className="zoom" onClick={() => setZoom(true)} aria-label="Phóng lớn mã nguồn" title="Z"><Icon n="zoom" s={24} /></button>
      </div>
      <div className="cs-model" data-in="4">
        <div className="floor" data-noswipe={read || undefined}><Stage frame={f} label={`${part.title}. ${f.say}`} /></div>
        <Steps frames={frames} player={player} read={read} />
      </div>
      {zoom && <Overlay label="Mã nguồn phóng lớn" onClose={() => setZoom(false)}><CodePanel id={part.code!} lines={f.lines} big /></Overlay>}
    </div>
  );
}
