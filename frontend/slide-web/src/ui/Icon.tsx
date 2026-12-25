const P = {
  prev: "M15 5l-7 7 7 7", next: "M9 5l7 7-7 7", grid: "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z", full: "M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5",
  play: "M7 4l13 8-13 8z", pause: "M7 4v16M17 4v16", replay: "M4 12a8 8 0 1 0 3-6.2M4 4v5h5", zoom: "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM16 16l5 5M8 11h6M11 8v6",
  close: "M5 5l14 14M19 5L5 19", notes: "M5 4h14v16H5zM8 9h8M8 13h8M8 17h5", help: "M9 9a3 3 0 1 1 4 3c-1 .5-1 1-1 2M12 18v.5", out: "M8 5H5v14h14v-3M13 5h6v6M19 5l-9 9", black: "M4 5h16v11H4zM9 20h6", stage: "M3 6h18v12H3z", up: "M5 15l7-7 7 7", down: "M5 9l7 7 7-7",
} as const;
export type IconName = keyof typeof P;
export function Icon({ n, s = 26 }: { n: IconName; s?: number }) {
  return <svg width={s} height={s} viewBox="0 0 24 24" fill={n === "play" ? "currentColor" : "none"} stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d={P[n]} /></svg>;
}
