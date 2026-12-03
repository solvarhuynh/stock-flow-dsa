import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";

interface DemoStep {
  title: string;
  route: string;
  tab?: string;
}

export const DEMO_STEPS: DemoStep[] = [
  { title: "Quản lý sản phẩm & Tra cứu Hash Table (M1)", route: "/products" },
  { title: "Tìm kiếm khoảng giá cây AVL (M2)", route: "/products", tab: "price-range" },
  { title: "Nhập / Xuất kho & Hoàn tác Stack (M3)", route: "/transactions" },
  { title: "Cảnh báo tồn kho & Top K Min Heap (M4)", route: "/alerts" },
  { title: "Báo cáo doanh thu theo ngày / tháng (M3)", route: "/reports" },
  { title: "Trực quan 4 cấu trúc dữ liệu", route: "/visualizer" },
  { title: "Đánh giá tìm kiếm (M2) & Heap (M4)", route: "/performance" },
];

interface DefenseModeValue {
  enabled: boolean;
  toggle: () => void;
  demoActive: boolean;
  stepIndex: number;
  startDemo: () => void;
  stopDemo: () => void;
  next: () => void;
  prev: () => void;
}

const DefenseModeContext = createContext<DefenseModeValue | null>(null);

export function DefenseModeProvider({ children }: { children: ReactNode }) {
  const [enabled, setEnabled] = useState(false);
  const [demoActive, setDemoActive] = useState(false);
  const [stepIndex, setStepIndex] = useState(0);

  const toggle = useCallback(() => {
    setEnabled((v) => {
      if (v) {
        setDemoActive(false);
        setStepIndex(0);
      }
      return !v;
    });
  }, []);

  const value = useMemo<DefenseModeValue>(
    () => ({
      enabled,
      toggle,
      demoActive,
      stepIndex,
      startDemo: () => {
        setEnabled(true);
        setStepIndex(0);
        setDemoActive(true);
      },
      stopDemo: () => setDemoActive(false),
      next: () => setStepIndex((i) => Math.min(DEMO_STEPS.length - 1, i + 1)),
      prev: () => setStepIndex((i) => Math.max(0, i - 1)),
    }),
    [enabled, toggle, demoActive, stepIndex],
  );

  return <DefenseModeContext.Provider value={value}>{children}</DefenseModeContext.Provider>;
}

export function useDefenseMode(): DefenseModeValue {
  const ctx = useContext(DefenseModeContext);
  if (!ctx) throw new Error("useDefenseMode phải được dùng bên trong DefenseModeProvider");
  return ctx;
}
