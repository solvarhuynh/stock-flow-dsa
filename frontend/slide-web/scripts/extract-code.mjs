// Trích nguyên văn các đoạn mã từ file .java của đồ án, giữ đúng số dòng, tô màu bằng Shiki.
// Chạy lại (npm run code) mỗi khi mã nguồn thay đổi. Script dừng nếu dòng đầu đoạn không còn khớp.
import { readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { codeToTokens } from "shiki";

const here = dirname(fileURLToPath(import.meta.url));
const repo = join(here, "../../..");
const M = "backend/members/";

// ranges: các khoảng dòng (tính cả hai đầu); expect: chuỗi phải có ở dòng đầu mỗi khoảng.
const EXCERPTS = {
  "hash.bam": { file: M + "m1-trung-nghia/hash.java", ranges: [[32, 34, "normalizeKey"], [37, 47, "computeHash"]] },
  "hash.tim": { file: M + "m1-trung-nghia/hash.java", ranges: [[55, 68, "findEntry"]] },
  "hash.them": { file: M + "m1-trung-nghia/hash.java", ranges: [[96, 112, "product put("]] },
  "hash.rehash": { file: M + "m1-trung-nghia/hash.java", ranges: [[139, 155, "rehash("]] },
  "avl.xoay": { file: M + "m2-thanh-huy/avl.java", ranges: [[67, 86, "rotateRight"]] },
  "avl.canbang": { file: M + "m2-thanh-huy/avl.java", ranges: [[89, 111, "rebalance"]] },
  "avl.khoang": { file: M + "m2-thanh-huy/avl.java", ranges: [[209, 223, "collectRange"]] },
  "stack.nut": { file: M + "m3-quang-huy/stack.java", ranges: [[10, 29, "class Node"]] },
  "stack.lifo": { file: M + "m3-quang-huy/stack.java", ranges: [[23, 43, "void push"]] },
  "stack.undo": {
    file: M + "m3-quang-huy/transactions.java",
    ranges: [[80, 85, "stockBefore"], [113, 117, "undoLatest"], [141, 146, "setStock(newStock)"], [172, 183, "transaction append"]],
  },
  "heap.len": { file: M + "m4-anh-khoi/heap.java", ranges: [[133, 142, "siftUp"], [165, 171, "void swap"]] },
  "heap.xuong": { file: M + "m4-anh-khoi/heap.java", ranges: [[145, 162, "siftDown"]] },
  "heap.topk": { file: M + "m4-anh-khoi/alerts.java", ranges: [[20, 50, "getTopLowestStock"]] },
  "sync.gia": { file: "backend/app/actions.java", ranges: [[63, 79, "oldPrice"]] },
  "csv.hai": { file: "backend/app/inventory_csv.java", ranges: [[81, 99, "previousProducts"]] },
};

const COMMENT = "#a9c3b6"; // chú thích tiếng Việt phải đọc được từ xa
// Giao diện vitesse-dark hơi tối khi chiếu, nên nâng sáng các màu nhưng giữ nguyên cách phân loại.
const BRIGHT = { "#666666": "#93ab9f", "#DBD7CAEE": "#f1efe6", "#BD976A": "#e3bd8f", "#CB7676": "#f09a92", "#80A665": "#a9d18a", "#4D9375": "#7fd0aa", "#C99076": "#eab397", "#4C9A91": "#82d1c7", "#C98A7D77": "#eab0a4", "#C98A7D": "#eab0a4", "#5DA994": "#82d1b9" };
const out = {};
for (const [id, spec] of Object.entries(EXCERPTS)) {
  const src = readFileSync(join(repo, spec.file), "utf8").replace(/\r\n/g, "\n");
  const all = src.split("\n");
  const { tokens } = await codeToTokens(src, { lang: "java", theme: "vitesse-dark" });
  const blocks = spec.ranges.map(([from, to, expect]) => {
    if (!all[from - 1].includes(expect)) {
      throw new Error(`${id}: dòng ${from} của ${spec.file} không còn chứa "${expect}". Hãy cập nhật khoảng dòng.`);
    }
    const lines = [];
    for (let n = from; n <= to; n++) {
      const text = all[n - 1];
      const indent = text.match(/^ */)[0].length;
      let skip = indent;
      const parts = [];
      for (const t of tokens[n - 1] ?? []) {
        let s = t.content;
        if (skip > 0) { const cut = Math.min(skip, s.length); s = s.slice(cut); skip -= cut; }
        if (!s) continue;
        const isComment = s.trimStart().startsWith("//") || parts.at(-1)?.[1] === COMMENT;
        parts.push([s, isComment ? COMMENT : (BRIGHT[t.color] ?? t.color)]);
      }
      lines.push({ n, indent, parts });
    }
    return lines;
  });
  const base = Math.min(...blocks.flat().filter((l) => l.parts.length).map((l) => l.indent));
  for (const l of blocks.flat()) l.indent = Math.max(0, l.indent - base);
  out[id] = { file: spec.file, name: spec.file.split("/").pop(), blocks };
}
writeFileSync(join(here, "../src/generated/code.json"), JSON.stringify(out));
console.log("Đã trích", Object.keys(out).length, "đoạn mã,", Object.values(out).flatMap((x) => x.blocks.flat()).length, "dòng.");
