import { Link, useNavigate, useRouterState } from "@tanstack/react-router";
import {
  Menu,
  PanelLeftClose,
  PanelLeftOpen,
  Presentation,
  Search,
  X,
} from "lucide-react";
import { useEffect, useState, type ReactNode } from "react";

import { CommandPalette, NAV_ITEMS } from "@/components/layout/CommandPalette";
import { Button } from "@/components/ui/basic";
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from "@/components/ui/sheet";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { DEMO_STEPS, useDefenseMode } from "@/context/defense-mode";
import { cn } from "@/lib/utils";

const MOBILE_NAV = NAV_ITEMS.slice(0, 4);
const NAV_GROUPS = [
  { label: "Nghiệp vụ kho", items: NAV_ITEMS.slice(0, 5) },
  { label: "Thuật toán & thực nghiệm", items: NAV_ITEMS.slice(5, 7) },
  { label: "Quản trị", items: NAV_ITEMS.slice(7) },
];

function UniversityLogo({ compact = false }: { compact?: boolean }) {
  return (
    <div
      className={cn(
        "grid shrink-0 place-items-center",
        compact ? "h-9 w-9" : "h-11 w-11",
      )}
    >
      <img
        src="/hcmute-logo.png"
        alt="Logo Đại học Công nghệ Kỹ thuật TP.HCM (HCMUTE)"
        className="h-full w-full rounded-lg bg-white p-1 object-contain"
      />
    </div>
  );
}

function SidebarContent({
  collapsed,
  onNavigate,
}: {
  collapsed: boolean;
  onNavigate?: () => void;
}) {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const isActive = (to: string) => (to === "/" ? pathname === "/" : pathname.startsWith(to));
  return (
    <div className="flex h-full flex-col overflow-hidden rounded-[28px] border border-sidebar-border bg-card/85 text-sidebar-foreground shadow-card backdrop-blur-xl">
      <div className={cn("flex h-[76px] shrink-0 items-center px-4", collapsed && "justify-center px-2")}>
        {collapsed ? (
          <div className="mx-auto grid h-11 w-11 place-items-center">
            <UniversityLogo compact />
          </div>
        ) : (
          <div className="flex items-center gap-3">
            <UniversityLogo compact />
            <div className="min-w-0">
              <p className="truncate text-base font-semibold tracking-tight text-foreground">
                StockFlow
              </p>
              <p className="text-[11px] text-muted-foreground">Quản lý kho hàng</p>
            </div>
          </div>
        )}
      </div>

      <nav className="min-h-0 flex-1 overflow-y-auto px-2.5 pb-2" aria-label="Menu chính">
        {NAV_GROUPS.map((group) => (
          <section key={group.label} aria-label={group.label} className="sidebar-group">
            {!collapsed ? (
              <h2 className="mb-2 px-3 text-[10px] font-semibold tracking-[0.12em] text-muted-foreground uppercase">
                {group.label}
              </h2>
            ) : null}
            <div className="space-y-1">
              {group.items.map((item) => (
                <Link
                  key={item.to}
                  to={item.to}
                  onClick={onNavigate}
                  aria-current={isActive(item.to) ? "page" : undefined}
                  title={collapsed ? item.label : undefined}
                  className={cn(
                    "flex min-h-10 items-center gap-3 rounded-full px-3.5 py-2 text-[13px] transition-all outline-none select-none focus-visible:ring-2 focus-visible:ring-sidebar-ring",
                    collapsed && "justify-center px-1.5",
                    isActive(item.to)
                      ? "bg-primary font-semibold text-primary-foreground shadow-pill"
                      : "font-medium text-sidebar-foreground hover:bg-muted/80 hover:text-foreground",
                  )}
                >
                  <span className="grid size-5 shrink-0 place-items-center">
                    <item.icon className="size-[18px]" strokeWidth={1.8} aria-hidden />
                  </span>
                  <span className={collapsed ? "sr-only" : "truncate"}>{item.label}</span>
                </Link>
              ))}
            </div>
          </section>
        ))}
      </nav>
      {!collapsed ? (
        <div className="shrink-0 px-3 pb-3">
          <div className="rounded-2xl bg-muted/70 px-3.5 py-3 text-[11px] leading-relaxed text-muted-foreground">
            <p className="font-semibold text-sidebar-foreground">HCMUTE · DASA230179</p>
            <p className="mt-0.5">GVHD: Lê Quang Thái</p>
          </div>
        </div>
      ) : null}
    </div>
  );
}

export function AppShell({ children }: { children: ReactNode }) {
  const [collapsed, setCollapsed] = useState(false);
  const [paletteOpen, setPaletteOpen] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const navigate = useNavigate();
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const defense = useDefenseMode();
  const step = DEMO_STEPS[defense.stepIndex];

  const openDemoStep = (target: (typeof DEMO_STEPS)[number]) => {
    if (target.route === "/products" && target.tab) {
      void navigate({ to: "/products", search: { tab: target.tab } });
    } else {
      void navigate({ to: target.route });
    }
  };

  useEffect(() => {
    const handleShortcut = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setPaletteOpen((current) => !current);
      }
    };
    window.addEventListener("keydown", handleShortcut);
    return () => window.removeEventListener("keydown", handleShortcut);
  }, []);

  return (
    <div className="flex min-h-screen w-full overflow-x-clip">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-[100] focus:rounded-full focus:bg-primary focus:px-4 focus:py-2 focus:text-sm focus:text-primary-foreground"
      >
        Bỏ qua tới nội dung chính
      </a>

      <aside
        className={cn(
          "print:hidden sticky top-0 z-40 hidden h-screen shrink-0 py-4 pl-4 lg:block",
          collapsed ? "w-[92px]" : "w-[276px]",
        )}
      >
        <SidebarContent collapsed={collapsed} />
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="print:hidden sticky top-0 z-30 border-b border-border/60 bg-background/75 backdrop-blur-xl">
          <div className="flex min-h-16 items-center gap-3 px-4 lg:px-8">
            <Sheet open={drawerOpen} onOpenChange={setDrawerOpen}>
              <SheetTrigger asChild>
                <Button variant="ghost" size="icon" className="lg:hidden" aria-label="Mở menu">
                  <Menu className="h-5 w-5" aria-hidden />
                </Button>
              </SheetTrigger>
              <SheetContent side="left" className="w-72 border-sidebar-border bg-background p-0" aria-describedby={undefined}>
                <SheetTitle className="sr-only">Điều hướng</SheetTitle>
                <SidebarContent collapsed={false} onNavigate={() => setDrawerOpen(false)} />
              </SheetContent>
            </Sheet>

            <div className="mr-1 lg:hidden">
              <UniversityLogo compact />
            </div>

            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  variant="ghost"
                  size="icon"
                  className="hidden lg:inline-flex"
                  onClick={() => setCollapsed((current) => !current)}
                  aria-label={collapsed ? "Mở rộng sidebar" : "Thu gọn sidebar"}
                >
                  {collapsed ? (
                    <PanelLeftOpen className="h-5 w-5" aria-hidden />
                  ) : (
                    <PanelLeftClose className="h-5 w-5" aria-hidden />
                  )}
                </Button>
              </TooltipTrigger>
              <TooltipContent>{collapsed ? "Mở rộng sidebar" : "Thu gọn sidebar"}</TooltipContent>
            </Tooltip>

            <span className="hidden min-w-0 truncate text-sm font-semibold text-foreground md:block">
              {NAV_ITEMS.find((item) => item.to === pathname)?.label ?? "StockFlow"}
            </span>
            <button
              type="button"
              onClick={() => setPaletteOpen(true)}
              className="ml-auto hidden h-10 w-full max-w-[320px] items-center gap-2 rounded-full border border-border bg-card px-4 text-left text-sm text-muted-foreground shadow-sm transition-colors hover:border-primary/40 focus-visible:border-primary focus-visible:ring-2 focus-visible:ring-ring/15 focus-visible:outline-none sm:flex"
            >
              <Search className="h-4 w-4 shrink-0" aria-hidden />
              <span className="truncate">Tra cứu SKU…</span>
              <kbd className="ml-auto rounded-full border border-border bg-muted px-2 py-0.5 text-[10px] font-medium text-muted-foreground">
                Ctrl K
              </kbd>
            </button>

            <Button
              variant="ghost"
              size="icon"
              className="ml-auto sm:hidden"
              onClick={() => setPaletteOpen(true)}
              aria-label="Mở tìm kiếm"
            >
              <Search className="h-5 w-5" aria-hidden />
            </Button>

            <Button
              variant={defense.enabled ? "default" : "outline"}
              size="sm"
              className="shrink-0 gap-1.5 rounded-full"
              onClick={defense.toggle}
              aria-pressed={defense.enabled}
              aria-label="Chế độ bảo vệ"
            >
              <Presentation className="h-4 w-4" aria-hidden />
              <span className="hidden sm:inline">Chế độ bảo vệ</span>
            </Button>
          </div>
        </header>

        {defense.enabled ? (
          <div className="print:hidden animate-slide-in-top border-b border-primary/15 bg-primary/6 px-4 py-2.5 lg:px-6">
            <div className="flex w-full flex-wrap items-center gap-3">
              <p className="flex items-center gap-2 text-sm font-semibold text-primary">
                <Presentation className="h-4 w-4" aria-hidden />
                Trình bày đồ án
              </p>
              {defense.demoActive ? (
                <div className="ml-auto flex flex-wrap items-center gap-2">
                  <span className="text-xs text-muted-foreground">
                    {defense.stepIndex + 1}/{DEMO_STEPS.length} · {step.title}
                  </span>
                  <Button
                    size="sm"
                    variant="outline"
                    onClick={() => {
                      const prevStep = DEMO_STEPS[Math.max(0, defense.stepIndex - 1)];
                      defense.prev();
                      openDemoStep(prevStep);
                    }}
                    disabled={defense.stepIndex === 0}
                  >
                    Trước
                  </Button>
                  <Button
                    size="sm"
                    onClick={() => {
                      const nextStep =
                        DEMO_STEPS[Math.min(DEMO_STEPS.length - 1, defense.stepIndex + 1)];
                      defense.next();
                      openDemoStep(nextStep);
                    }}
                    disabled={defense.stepIndex === DEMO_STEPS.length - 1}
                  >
                    Tiếp
                  </Button>
                  <Button size="sm" variant="ghost" onClick={defense.stopDemo}>
                    <X className="h-4 w-4" aria-hidden />
                    Thoát
                  </Button>
                </div>
              ) : (
                <Button
                  size="sm"
                  className="ml-auto"
                  onClick={() => {
                    defense.startDemo();
                    openDemoStep(DEMO_STEPS[0]);
                  }}
                >
                  Bắt đầu trình diễn
                </Button>
              )}
            </div>
            {defense.demoActive ? (
              <div className="mt-3 flex flex-wrap gap-2" aria-label="Các bước trình bày">
                {DEMO_STEPS.map((item, index) => (
                  <span key={item.route + item.title} className={cn("rounded-md px-2 py-1 text-xs", index === defense.stepIndex ? "bg-primary font-semibold text-white" : "text-muted-foreground")}>
                    {index + 1}. {item.title.split(" (")[0]}
                  </span>
                ))}
              </div>
            ) : null}
          </div>
        ) : null}

        <main
          id="main-content"
          className="mx-auto w-full max-w-[1500px] flex-1 px-4 pt-6 pb-[calc(6rem+env(safe-area-inset-bottom))] lg:px-8 lg:pt-7 lg:pb-10"
        >
          {children}
        </main>
      </div>

      <nav
        className="print:hidden fixed inset-x-3 bottom-[calc(.6rem+env(safe-area-inset-bottom))] z-30 grid grid-cols-4 rounded-full border border-border bg-card/95 px-1.5 py-1.5 shadow-pop backdrop-blur-xl md:hidden"
        aria-label="Menu nhanh"
      >
        {MOBILE_NAV.map((item) => {
          const active = item.to === "/" ? pathname === "/" : pathname.startsWith(item.to);
          return (
            <Link
              key={item.to}
              to={item.to}
              aria-current={active ? "page" : undefined}
              className={cn(
                "flex flex-col items-center gap-0.5 rounded-full px-1 py-1.5 text-[10px] font-medium transition-colors",
                active ? "bg-primary font-semibold text-primary-foreground" : "text-muted-foreground",
              )}
            >
              <item.icon className="h-5 w-5" aria-hidden />
              <span className="truncate">{item.label}</span>
            </Link>
          );
        })}
      </nav>

      <CommandPalette open={paletteOpen} onOpenChange={setPaletteOpen} />
    </div>
  );
}
