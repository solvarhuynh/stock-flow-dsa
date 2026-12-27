/** Tiêu đề hai dòng hai màu. Với `one` thì hai phần nằm trên cùng một dòng (dùng ở phụ lục). */
export function Title({ a, b, one }: { a: string; b: string; one?: boolean }) {
  return <h1 className={one ? "ttl one" : "ttl"} data-in="1"><span>{a}</span>{" "}<span>{b}</span></h1>;
}
