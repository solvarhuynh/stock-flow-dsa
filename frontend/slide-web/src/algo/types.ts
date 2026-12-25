// Mô hình khai báo dùng chung cho mọi cảnh minh họa thuật toán.
// Mỗi thuật toán chỉ sinh ra danh sách Frame; Stage lo phần vẽ và chuyển động.
export type Tone = "plain" | "active" | "hit" | "dim" | "bad" | "ghost" | "steel";

export interface Box {
  k: "box"; id: string; x: number; y: number; w: number; h: number; d?: number;
  label: string; sub?: string; tone?: Tone; size?: number; note?: string; noteTone?: "bad" | "ok" | "plain";
  /** Vị trí xuất phát khi hộp mới vào cảnh. */
  from?: [number, number]; lift?: number; delay?: number; z?: number;
}
export interface Edge {
  k: "edge"; id: string; a: string; b: string; kind?: "tree" | "next" | "ref" | "down"; tone?: "plain" | "active" | "hit" | "dim" | "bad"; z?: number;
}
export interface Label {
  k: "text"; id: string; x: number; y: number; text: string; size?: number; weight?: number;
  tone?: "ink" | "sub" | "pine" | "bad" | "light"; anchor?: "start" | "middle" | "end"; mono?: boolean; strike?: boolean; z?: number;
}
export interface Pill {
  k: "pill"; id: string; x: number; y: number; text: string; tone?: "ink" | "tape" | "pine" | "bad" | "soft"; anchor?: "start" | "middle" | "end";
  point?: [number, number]; size?: number; z?: number;
}
export interface Slab {
  k: "slab"; id: string; x: number; y: number; w: number; h: number; d?: number; tone?: "plain" | "active" | "dim" | "bad" | "pine"; label?: string; labelSize?: number; z?: number;
}
export interface Meter { k: "meter"; id: string; x: number; y: number; w: number; value: number; limit: number; max: number; text: string; bad?: boolean; z?: number }
export interface Zone { k: "zone"; id: string; x: number; y: number; w: number; h: number; label?: string; dashed?: boolean; tone?: "soft" | "bad" | "plain"; z?: number }

export type Item = Box | Edge | Label | Pill | Slab | Meter | Zone;

export interface Frame {
  items: Item[];
  /** Số dòng Java đang chạy ở bước này. */
  lines: number[];
  say: string;
  /** Thời lượng khi tự chạy (ms). */
  dur?: number;
}
