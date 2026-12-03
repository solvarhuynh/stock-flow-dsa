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
    <details key={String(enabled)} open={enabled} className="group rounded-lg border border-primary/20 bg-accent/60">
      <summary className="flex cursor-pointer list-none items-center gap-2 px-4 py-3 text-sm font-semibold text-primary focus-visible:outline-2 focus-visible:outline-ring">
        <BookOpen className="size-4" aria-hidden />
        {title}
        <ChevronDown className="ml-auto size-4 transition-transform group-open:rotate-180" aria-hidden />
      </summary>
      <div className="border-t border-primary/10 px-4 py-4">
        <ol className="grid gap-3 pl-5 text-sm text-slate-700 md:grid-cols-3 md:gap-8">
          {steps.map((step) => <li key={step} className="list-decimal pr-3">{step}</li>)}
        </ol>
        <p className="mt-4 text-xs text-muted-foreground">{complexity}</p>
      </div>
    </details>
  );
}
