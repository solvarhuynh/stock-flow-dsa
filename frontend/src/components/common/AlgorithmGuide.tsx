import { BookOpen, ChevronDown } from "lucide-react";
import { useDefenseMode } from "@/context/defense-mode";

export function AlgorithmGuide({
  title,
  steps,
  complexity,
}: {
  title: string;
  steps: string[];
  complexity: string;
}) {
  const { enabled } = useDefenseMode();
  return (
    <details key={String(enabled)} open={enabled} className="group rounded-2xl border border-border/80 bg-card/70">
      <summary className="flex cursor-pointer list-none items-center gap-2 px-4 py-3 text-[13px] font-semibold text-muted-foreground transition-colors hover:text-primary focus-visible:outline-2 focus-visible:outline-ring">
        <BookOpen className="size-4" aria-hidden />
        {title}
        <ChevronDown className="ml-auto size-4 transition-transform group-open:rotate-180" aria-hidden />
      </summary>
      <div className="border-t border-border/70 px-4 py-4">
        <ol className="grid gap-3 pl-5 text-sm text-foreground/80 md:grid-cols-3 md:gap-8">
          {steps.map((step) => <li key={step} className="list-decimal pr-3">{step}</li>)}
        </ol>
        <p className="mt-4 text-xs text-muted-foreground">{complexity}</p>
      </div>
    </details>
  );
}
