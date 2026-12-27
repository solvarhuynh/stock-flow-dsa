import { memo } from "react";

const STEP = 130; // mỗi slide đi thêm một đoạn dọc lối kho
const BAY = 380; const BEAMS = [236, 520, 804, 1030];

/** Dãy kệ kho vẽ nét mờ, nằm sau mọi slide. Chuyển slide thì cả dãy kệ trôi theo như đang đi dọc lối kho. */
export const Backdrop = memo(function Backdrop({ i, n }: { i: number; n: number }) {
  const W = 1920 + STEP * n; const bays = Math.ceil(W / BAY); let d = "", hatch = "";
  for (let b = 0; b <= bays; b++) {
    const x = b * BAY; d += `M${x} 0V1080M${x + 14} 0V1080M${x + 14} 0l26 -18V1062`;
    BEAMS.forEach((y, k) => {
      d += `M${x + 14} ${y}H${x + BAY}M${x + 14} ${y + 16}H${x + BAY}M${x + 40} ${y - 18}H${x + BAY}`;
      let cx = x + 58; // thùng hàng, kích thước lấy theo công thức cố định để lần nào vẽ cũng giống nhau
      for (let c = 0; c < 3; c++) {
        const r = (b * 7 + k * 5 + c * 3) % 6; const w = 62 + r * 7, h = 56 + ((r * 5) % 4) * 26;
        if (r !== 4) { d += `M${cx} ${y - 8}v${-h}h${w}v${h}zM${cx} ${y - 8 - h}l16 -12h${w}l-16 12M${cx + w + 16} ${y - 20 - h}v${h}l-16 12`; for (let q = 14; q < h; q += 14) hatch += `M${cx + w} ${y - 8 - q}l16 -12`; }
        cx += w + 26;
      }
    });
  }
  return <svg className="back" width={W} height={1080} viewBox={`0 0 ${W} 1080`} style={{ transform: `translateX(${-i * STEP}px)` }} aria-hidden="true" fill="none" stroke="currentColor"><path d={d} strokeWidth={2} /><path d={hatch} strokeWidth={2} /></svg>;
});
