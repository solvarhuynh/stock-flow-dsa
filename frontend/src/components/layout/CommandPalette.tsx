import { useNavigate } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import {
  ArrowLeftRight,
  BarChart3,
  Binary,
  ChartNoAxesCombined,
  Database,
  LayoutDashboard,
  PackageSearch,
  TriangleAlert,
} from "lucide-react";
import { useEffect, useState } from "react";
import {
  CommandDialog,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
  CommandSeparator,
} from "@/components/ui/command";
import { inventoryApi } from "@/services/api";
import { formatNumber, formatVnd } from "@/lib/format";

export const NAV_ITEMS = [
  { label: "Tổng quan", to: "/", icon: LayoutDashboard },
  { label: "Sản phẩm & Giá", to: "/products", icon: PackageSearch },
  { label: "Nhập / Xuất kho", to: "/transactions", icon: ArrowLeftRight },
  { label: "Cảnh báo tồn kho", to: "/alerts", icon: TriangleAlert },
  { label: "Báo cáo doanh thu", to: "/reports", icon: BarChart3 },
  { label: "Trực quan DSA", to: "/visualizer", icon: Binary },
  { label: "Hiệu năng", to: "/performance", icon: ChartNoAxesCombined },
  { label: "Hệ thống", to: "/system", icon: Database },
] as const;

export function CommandPalette({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (v: boolean) => void;
}) {
  const navigate = useNavigate();
  const [query, setQuery] = useState("");
  const [debounced, setDebounced] = useState("");

  useEffect(() => {
    const id = setTimeout(() => setDebounced(query), 200);
    return () => clearTimeout(id);
  }, [query]);

  const exactLookup = useQuery({
    queryKey: ["cmd-sku", debounced.trim()],
    queryFn: () => inventoryApi.lookupProduct(debounced.trim()),
    enabled: open && debounced.trim().length >= 3,
  });

  const go = (to: string) => {
    onOpenChange(false);
    setQuery("");
    void navigate({ to });
  };

  return (
    <CommandDialog open={open} onOpenChange={onOpenChange}>
      <CommandInput
        placeholder="Nhập mã SKU chính xác (O(1) Hash Table) hoặc chọn trang…"
        value={query}
        onValueChange={setQuery}
      />
      <CommandList>
        <CommandEmpty>Không tìm thấy kết quả phù hợp.</CommandEmpty>
        <CommandGroup heading="Điều hướng">
          {NAV_ITEMS.map((item) => (
            <CommandItem key={item.to} value={item.label} onSelect={() => go(item.to)}>
              <item.icon className="h-4 w-4" aria-hidden />
              {item.label}
            </CommandItem>
          ))}
        </CommandGroup>

        {exactLookup.data?.product ? (
          <>
            <CommandSeparator />
            <CommandGroup heading="Kết quả tra cứu SKU (Hash Table)">
              <CommandItem
                value={`${exactLookup.data.product.sku} ${exactLookup.data.product.name}`}
                onSelect={() => {
                  const sku = exactLookup.data!.product!.sku;
                  onOpenChange(false);
                  setQuery("");
                  void navigate({ to: "/products", search: { sku } });
                }}
              >
                <PackageSearch className="h-4 w-4" aria-hidden />
                <span className="font-mono text-xs">{exactLookup.data.product.sku}</span>
                <span className="truncate">{exactLookup.data.product.name}</span>
                <span className="ml-auto text-xs text-muted-foreground tnum">
                  {formatVnd(exactLookup.data.product.price)} · Tồn{" "}
                  {formatNumber(exactLookup.data.product.stock)}
                </span>
              </CommandItem>
            </CommandGroup>
          </>
        ) : null}
      </CommandList>
    </CommandDialog>
  );
}
