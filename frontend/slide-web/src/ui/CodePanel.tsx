import { useEffect, useMemo, useRef } from "react";
import code from "../generated/code.json";

type Line = { n: number; indent: number; parts: [string, string][] };
type Excerpt = { file: string; name: string; blocks: Line[][] };
export const CODE = code as unknown as Record<string, Excerpt>;
export type CodeId = keyof typeof code;

/** Đoạn mã trích nguyên văn từ file .java, giữ số dòng gốc; dòng đang chạy được tô sáng. */
export function CodePanel({ id, lines, big = false }: { id: CodeId; lines: number[]; big?: boolean }) {
  const ex = CODE[id]; const body = useRef<HTMLDivElement>(null); const on = useMemo(() => new Set(lines), [lines]);
  const key = `${id}:${lines.join()}`;
  useEffect(() => {
    const el = body.current; if (!el) return;
    const hot = el.querySelectorAll<HTMLElement>("[data-on=true]"); if (!hot.length) return;
    const top = hot[0].offsetTop, end = hot[hot.length - 1].offsetTop + hot[hot.length - 1].offsetHeight;
    const view = el.clientHeight; const mid = (top + end) / 2 - view / 2;
    // Chỉ cuộn khi dòng đang chạy nằm ngoài vùng nhìn thấy, tránh làm mã nhảy liên tục.
    if (top < el.scrollTop + 8 || end > el.scrollTop + view - 8) el.scrollTo({ top: Math.max(0, end - top > view ? top - 12 : mid), behavior: "smooth" });
  }, [key]);
  const first = ex.blocks[0][0].n, lastBlock = ex.blocks[ex.blocks.length - 1];
  return (
    <figure className={big ? "code code-big" : "code"} data-long={ex.blocks.flat().length > 20 || undefined}>
      <figcaption><b>{ex.name}</b><span>{ex.file.replace(`/${ex.name}`, "")}</span><i>dòng {first} đến {lastBlock[lastBlock.length - 1].n}</i></figcaption>
      <div className="code-body" ref={body} tabIndex={0} aria-label={`Mã nguồn ${ex.file}`}>
        {ex.blocks.map((b, bi) => (
          <div key={b[0].n}>
            {bi > 0 && <div className="fold" aria-hidden="true">lược dòng {ex.blocks[bi - 1].at(-1)!.n + 1} đến {b[0].n - 1}</div>}
            {b.map((l) => (
              <div className="ln" key={l.n} data-on={on.has(l.n)}>
                <span className="no" aria-hidden="true">{l.n}</span>
                <code style={{ paddingLeft: `${l.indent * 0.5 + 1}em`, textIndent: "-1em" }}>{l.parts.length ? l.parts.map(([t, c], i) => <span key={i} style={{ color: c }}>{t}</span>) : " "}</code>
              </div>
            ))}
          </div>
        ))}
      </div>
    </figure>
  );
}
