import { useCallback, useEffect, useRef, useState } from "react";
import demo from "../generated/demo.json";
import { useKeys, useSlide } from "./context";
import { useReducedMotion } from "./hooks";
import { Icon } from "./Icon";
import { Title } from "./Title";

export interface Mark { title: string; note: string }
type Clip = { src: string; poster: string; duration: number; marks: { t: number; still: string }[] };
const CLIPS = demo as Record<string, Clip>;
const mmss = (s: number) => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, "0")}`;

/** Slide demo: danh sách mốc bên trái, video quay từ hệ thống thật bên phải. */
export function Demo({ clip, title, marks, live }: { clip: string; title: [string, string]; marks: Mark[]; live: string }) {
  const { part, setPart } = useSlide(); const c = CLIPS[clip]; const still = useReducedMotion();
  const v = useRef<HTMLVideoElement>(null); const [time, setTime] = useState(c.marks[part]?.t ?? 0);
  const [playing, setPlaying] = useState(false); const [bad, setBad] = useState(false); const [zoom, setZoom] = useState(false);
  const own = useRef(part); // mốc do chính thời gian phát quyết định, để phân biệt với mốc người dùng chọn
  const end = (i: number) => c.marks[i + 1]?.t ?? c.duration;
  const seek = useCallback((i: number, play = true) => { const el = v.current; own.current = i; setTime(c.marks[i].t); if (!el) return; el.currentTime = c.marks[i].t + 0.02; if (play) void el.play().catch(() => setPlaying(false)); }, [c]);

  useEffect(() => { if (part !== own.current) seek(part); }, [part, seek]);
  useEffect(() => {
    const el = v.current; if (!el) return;
    el.muted = true; el.currentTime = c.marks[own.current].t + 0.02;
    if (!still) void el.play().catch(() => setPlaying(false));
    return () => { el.pause(); };
  }, [c, still]);
  const onTime = () => {
    const t = v.current!.currentTime; setTime(t);
    let i = 0; while (i + 1 < c.marks.length && t >= c.marks[i + 1].t) i++;
    if (i !== own.current && !v.current!.seeking) { own.current = i; setPart(i); }
  };
  const toggle = () => { const el = v.current; if (!el || bad) return; if (el.paused) { if (el.ended) el.currentTime = 0; void el.play().catch(() => undefined); } else el.pause(); };
  useKeys({ play: toggle, replay: () => seek(part), zoom: () => setZoom((z) => !z), esc: zoom ? () => setZoom(false) : undefined, up: () => { const el = v.current; if (el) el.currentTime = Math.max(0, el.currentTime - 3); }, down: () => { const el = v.current; if (el) el.currentTime = Math.min(c.duration, el.currentTime + 3); } });

  const screen = bad
    ? <figure className="fallback"><img src={c.marks[part].still} alt={`${marks[part].title}: ${marks[part].note}`} /><figcaption>Không phát được video, đang hiện ảnh chụp của mốc này.</figcaption></figure>
    : <video ref={v} src={c.src} poster={c.poster} muted playsInline preload="auto" onTimeUpdate={onTime} onPlay={() => setPlaying(true)} onPause={() => setPlaying(false)} onError={() => setBad(true)} onClick={toggle} aria-label={`Video quay sẵn: ${title.join(" ")}`} />;
  return (
    <div className="dm" data-zoom={zoom || undefined}>
      <div className="dm-side">
        <Title a={title[0]} b={title[1]} />
        <ol className="marks" data-in="2">
          {marks.map((m, i) => {
            const pr = i < part ? 1 : i > part ? 0 : Math.min(1, Math.max(0, (time - c.marks[i].t) / (end(i) - c.marks[i].t)));
            return <li key={m.title}><button onClick={() => { setPart(i); seek(i); }} aria-current={i === part ? "step" : undefined}><i>{i + 1}</i><span><b>{m.title}</b><small>{m.note}</small></span><em style={{ transform: `scaleX(${pr})` }} /></button></li>;
          })}
        </ol>
        <div className="dm-tools" data-in="3">
          <button onClick={toggle} disabled={bad}><Icon n={playing ? "pause" : "play"} s={22} />{playing ? "Tạm dừng" : "Phát"}</button>
          <button onClick={() => seek(part)} disabled={bad}><Icon n="replay" s={22} />Xem lại đoạn</button>
          <button onClick={() => setZoom(true)}><Icon n="zoom" s={22} />Phóng lớn</button>
        </div>
        <p className="live" data-in="3"><a href={live} target="_blank" rel="noreferrer">Mở demo trực tiếp <Icon n="out" s={20} /></a><span>Cần chạy npm run dev trên máy trình bày.</span></p>
      </div>
      <div className="laptop" data-in="4" data-noswipe>
        <div className="tilt">
        <div className="lid">{screen}<span className="tag">Video quay sẵn từ hệ thống thật, {mmss(time)} / {mmss(c.duration)}</span></div>
        <div className="deck-base" />
        </div>
        {zoom && <button className="unzoom" onClick={() => setZoom(false)} autoFocus><Icon n="close" s={24} />Thu nhỏ</button>}
      </div>
    </div>
  );
}
