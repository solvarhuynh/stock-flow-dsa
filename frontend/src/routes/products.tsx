import { AlgorithmGuide } from "@/components/common/AlgorithmGuide";
import { createFileRoute } from "@tanstack/react-router";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { Pencil, Plus, Search, SlidersHorizontal, Trash2 } from "lucide-react";
import { toast } from "sonner";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import {
  Button,
  Input,
  Label,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/basic";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PageHeader } from "@/components/layout/PageHeader";
import { ComplexityChip, StockStatusBadge } from "@/components/common/badges";
import { EmptyState, ErrorState, LoadingBlock } from "@/components/common/states";
import { Pagination } from "@/components/common/Pagination";
import { inventoryApi } from "@/services/api";
import { formatMs, formatNumber, formatVnd } from "@/lib/format";
import type { Product } from "@/core/types";

export const Route = createFileRoute("/products")({
  validateSearch: (search: Record<string, unknown>): { sku?: string; tab?: string } => ({
    sku: typeof search.sku === "string" ? search.sku : undefined,
    tab: typeof search.tab === "string" ? search.tab : undefined,
  }),
  head: () => ({ meta: [{ title: "Sản phẩm & Khoảng giá — StockFlow" }] }),
  component: ProductsPage,
});

function ProductsPage() {
  const { sku: initialSku, tab: initialTab } = Route.useSearch();
  const qc = useQueryClient();

  const [activeTab, setActiveTab] = useState(initialTab === "price-range" ? "price-range" : "catalog");
  const [lookupInput, setLookupInput] = useState(initialSku ?? "");
  const [lookupSku, setLookupSku] = useState(initialSku ?? "");

  useEffect(() => {
    if (initialSku) {
      setLookupInput(initialSku);
      setLookupSku(initialSku);
      setActiveTab("catalog");
    }
  }, [initialSku]);

  useEffect(() => {
    if (initialTab === "price-range") {
      setActiveTab("price-range");
    }
  }, [initialTab]);

  const [category, setCategory] = useState("all");
  const [status, setStatus] = useState("all");
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(1);
  const pageSize = 20;

  // AVL Price Range state
  const [minPrice, setMinPrice] = useState("200000");
  const [maxPrice, setMaxPrice] = useState("800000");
  const [rangeQueryParams, setRangeQueryParams] = useState<{ min: number; max: number }>({
    min: 200_000,
    max: 800_000,
  });

  // Create/Edit modal state
  const [createOpen, setCreateOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<Product | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Product | null>(null);

  const [formSku, setFormSku] = useState("");
  const [formName, setFormName] = useState("");
  const [formCategory, setFormCategory] = useState("Điện tử");
  const [formPrice, setFormPrice] = useState("350000");
  const [formStock, setFormStock] = useState("25");
  const [formReorder, setFormReorder] = useState("10");
  const [formError, setFormError] = useState("");

  const productsQuery = useQuery({
    queryKey: ["products", category, status, keyword, page],
    queryFn: () =>
      inventoryApi.getProducts({ category, status, keyword, page, pageSize }),
  });

  const lookupQuery = useQuery({
    queryKey: ["product-lookup", lookupSku],
    queryFn: () => inventoryApi.lookupProduct(lookupSku),
    enabled: lookupSku.trim().length > 0,
  });

  const rangeQuery = useQuery({
    queryKey: ["price-range", rangeQueryParams.min, rangeQueryParams.max],
    queryFn: () => inventoryApi.searchByPriceRange(rangeQueryParams.min, rangeQueryParams.max, 300),
  });

  const createMutation = useMutation({
    mutationFn: () => {
      const price = Number(formPrice);
      const stock = Number(formStock);
      const reorder = Number(formReorder);
      if (!formSku.trim() || !formName.trim() || !formCategory.trim()) {
        throw new Error("Vui lòng nhập đầy đủ mã SKU, tên sản phẩm và danh mục.");
      }
      if (!Number.isInteger(price) || price < 0) {
        throw new Error("Giá bán phải là số nguyên không âm (VND).");
      }
      if (!Number.isInteger(stock) || stock < 0 || !Number.isInteger(reorder) || reorder < 0) {
        throw new Error("Tồn kho và ngưỡng cảnh báo phải là số nguyên không âm.");
      }
      setFormError("");
      return inventoryApi.createProduct({
        sku: formSku.trim(),
        name: formName.trim(),
        category: formCategory.trim(),
        price,
        stock,
        reorderLevel: reorder,
      });
    },
    onSuccess: (created) => {
      toast.success(`Đã thêm sản phẩm ${created.sku} vào Hash Table, AVL và Min Heap.`);
      setCreateOpen(false);
      setFormError("");
      setFormSku("");
      setFormName("");
      void qc.invalidateQueries();
    },
    onError: (err) => {
      const msg = err instanceof Error ? err.message : "Không thể thêm sản phẩm.";
      setFormError(msg);
      toast.error(msg);
    },
  });

  const updateMutation = useMutation({
    mutationFn: () => {
      const price = Number(formPrice);
      const reorder = Number(formReorder);
      if (!formName.trim() || !formCategory.trim()) {
        throw new Error("Tên sản phẩm và danh mục không được để trống.");
      }
      if (!Number.isInteger(price) || price < 0 || !Number.isInteger(reorder) || reorder < 0) {
        throw new Error("Giá bán và ngưỡng cảnh báo phải là số nguyên không âm.");
      }
      setFormError("");
      return inventoryApi.updateProduct({
        sku: editTarget!.sku,
        name: formName.trim(),
        category: formCategory.trim(),
        price,
        reorderLevel: reorder,
      });
    },
    onSuccess: (updated) => {
      toast.success(`Đã cập nhật ${updated.sku} (đồng bộ chỉ mục giá AVL).`);
      setEditTarget(null);
      setFormError("");
      void qc.invalidateQueries();
    },
    onError: (err) => {
      const msg = err instanceof Error ? err.message : "Không thể cập nhật.";
      setFormError(msg);
      toast.error(msg);
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (sku: string) => inventoryApi.deleteProduct(sku),
    onSuccess: (res) => {
      toast.success(`Đã xóa sản phẩm ${res.sku} khỏi kho (lịch sử giao dịch vẫn được giữ).`);
      setDeleteTarget(null);
      void qc.invalidateQueries();
    },
    onError: (err) => toast.error(err instanceof Error ? err.message : "Không thể xóa sản phẩm."),
  });

  const openEdit = (p: Product) => {
    setFormError("");
    setEditTarget(p);
    setFormName(p.name);
    setFormCategory(p.category);
    setFormPrice(String(p.price));
    setFormReorder(String(p.reorderLevel));
  };

  const handleRangeSearch = () => {
    const min = Number(minPrice);
    const max = Number(maxPrice);
    if (!Number.isInteger(min) || !Number.isInteger(max) || min < 0 || max < 0) {
      toast.error("Giá tối thiểu và tối đa phải là số nguyên không âm (VND).");
      return;
    }
    if (min > max) {
      toast.error("Giá tối thiểu không được lớn hơn giá tối đa.");
      return;
    }
    setRangeQueryParams({ min, max });
  };

  const totalPages = Math.max(1, Math.ceil((productsQuery.data?.total ?? 0) / pageSize));

  return (
    <div className="space-y-5">
      <PageHeader
        title="Danh mục sản phẩm"
        actions={
          <Button
            onClick={() => {
              setFormSku("");
              setFormName("");
              setFormCategory("Điện tử");
              setFormPrice("350000");
              setFormStock("20");
              setFormReorder("10");
              setFormError("");
              setCreateOpen(true);
            }}
            className="gap-1.5"
          >
            <Plus className="h-4 w-4" aria-hidden />
            Thêm sản phẩm
          </Button>
        }
      />

      <AlgorithmGuide title="Luồng xử lý sản phẩm và tìm kiếm" steps={["Tra SKU chính xác qua bảng băm tự cài đặt; tìm tên và lọc danh mục bằng cách duyệt danh sách.", "Tìm khoảng giá bằng cây AVL, cắt các nhánh ngoài khoảng và trả kết quả tăng dần.", "Khi lưu sản phẩm, đồng bộ bảng băm, AVL, Min Heap rồi lưu CSV."]} complexity="Tra SKU O(1) trung bình · Khoảng giá O(log n + k) · Lọc danh sách O(n), chưa kể sắp xếp và lưu CSV." />

      <Tabs value={activeTab} onValueChange={setActiveTab} className="space-y-4">
        <TabsList>
          <TabsTrigger value="catalog">Quản lý & Tra cứu SKU (Hash Table · M1)</TabsTrigger>
          <TabsTrigger value="price-range">Tìm theo khoảng giá (AVL Tree · M2)</TabsTrigger>
        </TabsList>

        <TabsContent value="catalog" className="space-y-4">
          {/* Exact SKU Hash Table Lookup */}
          <section className="surface-card p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <h2 className="text-sm font-semibold">Tra cứu chính xác theo mã SKU</h2>
                <ComplexityChip>Hash Table · O(1) TB</ComplexityChip>
              </div>
            </div>
            <form
              className="mt-3 flex flex-wrap gap-2"
              onSubmit={(e) => {
                e.preventDefault();
                setLookupSku(lookupInput.trim());
              }}
            >
              <div className="relative min-w-[240px] flex-1">
                <Search className="absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  value={lookupInput}
                  onChange={(e) => setLookupInput(e.target.value)}
                  placeholder="Nhập mã SKU (vd: SF-000001)…"
                  className="pl-9 font-mono"
                />
              </div>
              <Button type="submit">Tra cứu O(1)</Button>
              {lookupSku ? (
                <Button
                  type="button"
                  variant="ghost"
                  onClick={() => {
                    setLookupInput("");
                    setLookupSku("");
                  }}
                >
                  Xóa
                </Button>
              ) : null}
            </form>

            {lookupQuery.data ? (
              <div className="mt-3 rounded-md border border-border bg-muted/40 p-3 text-xs">
                <div className="flex flex-wrap items-center gap-x-4 gap-y-1 font-mono text-slate-600">
                  <span>hash = {lookupQuery.data.trace.hashValue}</span>
                  <span>bucket = [{lookupQuery.data.trace.bucketIndex}]</span>
                  <span>so sánh = {lookupQuery.data.trace.comparisons}</span>
                  <span>thời gian = {formatMs(lookupQuery.data.trace.elapsedMs)}</span>
                </div>
                {lookupQuery.data.product ? (
                  <div className="mt-2 flex flex-wrap items-center justify-between gap-2 border-t border-border pt-2">
                    <div>
                      <span className="font-mono font-semibold text-primary">
                        {lookupQuery.data.product.sku}
                      </span>{" "}
                      — <span className="font-medium text-slate-900">{lookupQuery.data.product.name}</span>{" "}
                      <span className="text-muted-foreground">({lookupQuery.data.product.category})</span>
                    </div>
                    <div className="flex items-center gap-3">
                      <span className="font-semibold tnum">{formatVnd(lookupQuery.data.product.price)}</span>
                      <span className="tnum">Tồn: {formatNumber(lookupQuery.data.product.stock)}</span>
                      <StockStatusBadge status={lookupQuery.data.product.status} />
                      <Button size="sm" variant="outline" onClick={() => openEdit(lookupQuery.data!.product!)}>
                        Sửa
                      </Button>
                    </div>
                  </div>
                ) : (
                  <p className="mt-2 text-destructive">
                    Không tìm thấy sản phẩm có mã SKU "{lookupSku}".
                  </p>
                )}
              </div>
            ) : null}
          </section>

          {/* Product Catalog Table */}
          <section className="surface-card p-4">
            <div className="flex flex-wrap items-center gap-3">
              <Input
                value={keyword}
                onChange={(e) => {
                  setKeyword(e.target.value);
                  setPage(1);
                }}
                placeholder="Lọc theo tên, SKU hoặc danh mục…"
                className="max-w-xs"
              />
              <Select
                value={category}
                onValueChange={(v) => {
                  setCategory(v);
                  setPage(1);
                }}
              >
                <SelectTrigger className="w-[180px]">
                  <SelectValue placeholder="Danh mục" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">Tất cả danh mục</SelectItem>
                  {(productsQuery.data?.categories ?? []).map((cat) => (
                    <SelectItem key={cat} value={cat}>
                      {cat}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>

              <Select
                value={status}
                onValueChange={(v) => {
                  setStatus(v);
                  setPage(1);
                }}
              >
                <SelectTrigger className="w-[170px]">
                  <SelectValue placeholder="Trạng thái" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">Tất cả trạng thái</SelectItem>
                  <SelectItem value="in_stock">Còn hàng</SelectItem>
                  <SelectItem value="low_stock">Sắp hết</SelectItem>
                  <SelectItem value="out_of_stock">Hết hàng</SelectItem>
                </SelectContent>
              </Select>

              <span className="ml-auto text-sm text-muted-foreground tnum">
                {formatNumber(productsQuery.data?.total ?? 0)} sản phẩm
              </span>
            </div>

            {productsQuery.isPending ? (
              <LoadingBlock rows={6} className="mt-4" />
            ) : productsQuery.isError ? (
              <div className="mt-4">
                <ErrorState onRetry={() => productsQuery.refetch()} />
              </div>
            ) : productsQuery.data.items.length === 0 ? (
              <EmptyState
                title="Không có sản phẩm phù hợp"
                description="Thử thay đổi bộ lọc hoặc thêm sản phẩm mới."
              />
            ) : (
              <>
                <div className="mt-4 overflow-x-auto rounded-md border border-border">
                  <Table className="min-w-[780px]">
                    <TableHeader>
                      <TableRow>
                        <TableHead>SKU</TableHead>
                        <TableHead>Tên sản phẩm</TableHead>
                        <TableHead>Danh mục</TableHead>
                        <TableHead className="text-right">Giá bán (VND)</TableHead>
                        <TableHead className="text-right">Tồn kho</TableHead>
                        <TableHead className="text-right">Ngưỡng</TableHead>
                        <TableHead>Trạng thái</TableHead>
                        <TableHead className="text-right">Thao tác</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {productsQuery.data.items.map((p) => (
                        <TableRow key={p.sku}>
                          <TableCell className="font-mono text-xs font-medium">{p.sku}</TableCell>
                          <TableCell className="max-w-[240px] truncate text-sm">{p.name}</TableCell>
                          <TableCell className="text-sm text-muted-foreground">{p.category}</TableCell>
                          <TableCell className="text-right font-medium tnum">
                            {formatVnd(p.price)}
                          </TableCell>
                          <TableCell className="text-right font-semibold tnum">
                            {formatNumber(p.stock)}
                          </TableCell>
                          <TableCell className="text-right text-sm text-muted-foreground tnum">
                            {formatNumber(p.reorderLevel)}
                          </TableCell>
                          <TableCell>
                            <StockStatusBadge status={p.status} />
                          </TableCell>
                          <TableCell className="text-right">
                            <div className="inline-flex items-center gap-1">
                              <Button
                                size="icon"
                                variant="ghost"
                                aria-label={`Sửa ${p.sku}`}
                                onClick={() => openEdit(p)}
                              >
                                <Pencil className="h-4 w-4" />
                              </Button>
                              <Button
                                size="icon"
                                variant="ghost"
                                aria-label={`Xóa ${p.sku}`}
                                onClick={() => setDeleteTarget(p)}
                              >
                                <Trash2 className="h-4 w-4 text-destructive" />
                              </Button>
                            </div>
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </div>

                <div className="mt-4">
                  <Pagination
                    from={(page - 1) * pageSize + 1}
                    to={Math.min(page * pageSize, productsQuery.data.total)}
                    total={productsQuery.data.total}
                    unit="sản phẩm"
                    page={page}
                    pageCount={totalPages}
                    onPrev={() => setPage((p) => Math.max(1, p - 1))}
                    onNext={() => setPage((p) => Math.min(totalPages, p + 1))}
                  />
                </div>
              </>
            )}
          </section>
        </TabsContent>

        <TabsContent value="price-range" className="space-y-4">
          <section className="surface-card p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="text-base font-semibold">
                  Tìm kiếm sản phẩm theo khoảng giá (Cây AVL)
                </h2>
                <p className="text-sm text-muted-foreground">
                  Duyệt nhánh hợp lệ bằng khóa kết hợp (price, SKU), trả về danh sách tăng dần theo giá.
                </p>
              </div>
              <ComplexityChip>PriceAVLTree · O(log n + k)</ComplexityChip>
            </div>

            <div className="mt-4 flex flex-wrap items-end gap-3">
              <div className="space-y-1">
                <Label htmlFor="avl-min">Giá tối thiểu (VND)</Label>
                <Input
                  id="avl-min"
                  type="number"
                  min={0}
                  step={5000}
                  value={minPrice}
                  onChange={(e) => setMinPrice(e.target.value)}
                  className="w-44 tnum"
                />
              </div>
              <div className="space-y-1">
                <Label htmlFor="avl-max">Giá tối đa (VND)</Label>
                <Input
                  id="avl-max"
                  type="number"
                  min={0}
                  step={5000}
                  value={maxPrice}
                  onChange={(e) => setMaxPrice(e.target.value)}
                  className="w-44 tnum"
                />
              </div>
              <Button onClick={handleRangeSearch} className="gap-1.5">
                <SlidersHorizontal className="h-4 w-4" aria-hidden />
                Tìm trên cây AVL
              </Button>
            </div>

            {rangeQuery.data ? (
              <div className="mt-4 grid gap-3 sm:grid-cols-4">
                <div className="rounded-md border border-border bg-muted/30 p-3">
                  <p className="text-sm text-muted-foreground">Sản phẩm khớp</p>
                  <p className="mt-1 text-lg font-bold tnum">
                    {formatNumber(rangeQuery.data.totalMatches)}
                  </p>
                </div>
                <div className="rounded-md border border-border bg-muted/30 p-3">
                  <p className="text-sm text-muted-foreground">Số nút AVL đã duyệt</p>
                  <p className="mt-1 text-lg font-bold tnum">
                    {formatNumber(rangeQuery.data.visitedNodes)} /{" "}
                    {formatNumber(rangeQuery.data.totalNodes)}
                  </p>
                </div>
                <div className="rounded-md border border-border bg-muted/30 p-3">
                  <p className="text-sm text-muted-foreground">Tỉ lệ cắt tỉa nhánh</p>
                  <p className="mt-1 text-lg font-bold text-primary tnum">
                    {rangeQuery.data.totalNodes > 0
                      ? `${(
                          (1 - rangeQuery.data.visitedNodes / rangeQuery.data.totalNodes) *
                          100
                        ).toFixed(1)}%`
                      : "0%"}
                  </p>
                </div>
                <div className="rounded-md border border-border bg-muted/30 p-3">
                  <p className="text-sm text-muted-foreground">Thời gian truy vấn</p>
                  <p className="mt-1 text-lg font-bold tnum">
                    {formatMs(rangeQuery.data.elapsedMs)}
                  </p>
                </div>
              </div>
            ) : null}

            {rangeQuery.isPending ? (
              <LoadingBlock rows={5} className="mt-4" />
            ) : rangeQuery.isError ? (
              <div className="mt-4">
                <ErrorState onRetry={() => rangeQuery.refetch()} />
              </div>
            ) : rangeQuery.data.items.length === 0 ? (
              <EmptyState
                title="Không có sản phẩm trong khoảng giá này"
                description="Cây AVL đã bỏ qua các nhánh ngoài khoảng giá và trả về rỗng."
              />
            ) : (
              <div className="mt-4 overflow-x-auto rounded-md border border-border">
                <Table className="min-w-[700px]">
                  <TableHeader>
                    <TableRow>
                      <TableHead>SKU</TableHead>
                      <TableHead>Tên sản phẩm</TableHead>
                      <TableHead>Danh mục</TableHead>
                      <TableHead className="text-right">Giá bán (tăng dần)</TableHead>
                      <TableHead className="text-right">Tồn kho</TableHead>
                      <TableHead>Trạng thái</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rangeQuery.data.items.map((p) => (
                      <TableRow key={p.sku}>
                        <TableCell className="font-mono text-xs font-medium">{p.sku}</TableCell>
                        <TableCell className="text-sm">{p.name}</TableCell>
                        <TableCell className="text-sm text-muted-foreground">{p.category}</TableCell>
                        <TableCell className="text-right font-semibold text-primary tnum">
                          {formatVnd(p.price)}
                        </TableCell>
                        <TableCell className="text-right tnum">{formatNumber(p.stock)}</TableCell>
                        <TableCell>
                          <StockStatusBadge status={p.status} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
            )}
          </section>
        </TabsContent>
      </Tabs>

      {/* Create Product Dialog */}
      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Thêm sản phẩm mới</DialogTitle>
            <DialogDescription>
              Sản phẩm sẽ được đồng bộ vào Hash Table, AVL Tree, Min Heap và lưu CSV.
            </DialogDescription>
          </DialogHeader>
          <div className="grid gap-3 py-2">
            <div className="grid gap-1">
              <Label htmlFor="c-sku">Mã SKU (duy nhất)</Label>
              <Input
                id="c-sku"
                value={formSku}
                onChange={(e) => setFormSku(e.target.value)}
                placeholder="VD: SF-DEMO-001"
                className="font-mono"
              />
            </div>
            <div className="grid gap-1">
              <Label htmlFor="c-name">Tên sản phẩm</Label>
              <Input
                id="c-name"
                value={formName}
                onChange={(e) => setFormName(e.target.value)}
                placeholder="VD: Bàn phím cơ không dây"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="grid gap-1">
                <Label htmlFor="c-cat">Danh mục</Label>
                <Input
                  id="c-cat"
                  value={formCategory}
                  onChange={(e) => setFormCategory(e.target.value)}
                />
              </div>
              <div className="grid gap-1">
                <Label htmlFor="c-price">Giá bán (VND)</Label>
                <Input
                  id="c-price"
                  type="number"
                  min={0}
                  value={formPrice}
                  onChange={(e) => setFormPrice(e.target.value)}
                />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="grid gap-1">
                <Label htmlFor="c-stock">Tồn kho ban đầu</Label>
                <Input
                  id="c-stock"
                  type="number"
                  min={0}
                  value={formStock}
                  onChange={(e) => setFormStock(e.target.value)}
                />
              </div>
              <div className="grid gap-1">
                <Label htmlFor="c-reorder">Ngưỡng cảnh báo</Label>
                <Input
                  id="c-reorder"
                  type="number"
                  min={0}
                  value={formReorder}
                  onChange={(e) => setFormReorder(e.target.value)}
                />
              </div>
            </div>
          </div>
          {formError ? <p className="text-xs font-medium text-destructive">{formError}</p> : null}
          <DialogFooter>
            <Button variant="outline" onClick={() => setCreateOpen(false)}>
              Hủy
            </Button>
            <Button onClick={() => createMutation.mutate()} disabled={createMutation.isPending}>
              {createMutation.isPending ? "Đang lưu…" : "Thêm sản phẩm"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Edit Product Dialog */}
      <Dialog open={editTarget !== null} onOpenChange={(o) => !o && setEditTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa thông tin sản phẩm</DialogTitle>
            <DialogDescription>
              SKU: <span className="font-mono font-semibold">{editTarget?.sku}</span> (khóa cố định).
              Nếu đổi giá, cây AVL sẽ xóa khóa cũ và chèn khóa mới.
            </DialogDescription>
          </DialogHeader>
          <div className="grid gap-3 py-2">
            <div className="grid gap-1">
              <Label htmlFor="e-name">Tên sản phẩm</Label>
              <Input
                id="e-name"
                value={formName}
                onChange={(e) => setFormName(e.target.value)}
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="grid gap-1">
                <Label htmlFor="e-cat">Danh mục</Label>
                <Input
                  id="e-cat"
                  value={formCategory}
                  onChange={(e) => setFormCategory(e.target.value)}
                />
              </div>
              <div className="grid gap-1">
                <Label htmlFor="e-price">Giá bán (VND)</Label>
                <Input
                  id="e-price"
                  type="number"
                  min={0}
                  value={formPrice}
                  onChange={(e) => setFormPrice(e.target.value)}
                />
              </div>
            </div>
            <div className="grid gap-1">
              <Label htmlFor="e-reorder">Ngưỡng cảnh báo tồn kho</Label>
              <Input
                id="e-reorder"
                type="number"
                min={0}
                value={formReorder}
                onChange={(e) => setFormReorder(e.target.value)}
              />
            </div>
          </div>
          {formError ? <p className="text-xs font-medium text-destructive">{formError}</p> : null}
          <DialogFooter>
            <Button variant="outline" onClick={() => setEditTarget(null)}>
              Hủy
            </Button>
            <Button onClick={() => updateMutation.mutate()} disabled={updateMutation.isPending}>
              {updateMutation.isPending ? "Đang lưu…" : "Lưu thay đổi"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Delete Confirm AlertDialog */}
      <AlertDialog open={deleteTarget !== null} onOpenChange={(o) => !o && setDeleteTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Xác nhận xóa sản phẩm</AlertDialogTitle>
            <AlertDialogDescription>
              Xóa <span className="font-mono font-semibold">{deleteTarget?.sku}</span> —{" "}
              {deleteTarget?.name} khỏi Hash Table, cây AVL và Min Heap? Lịch sử giao dịch cũ vẫn
              được lưu để đối chiếu.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Hủy</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive text-white hover:bg-destructive/90"
              onClick={() => deleteTarget && deleteMutation.mutate(deleteTarget.sku)}
              disabled={deleteMutation.isPending}
            >
              {deleteMutation.isPending ? "Đang xóa…" : "Xóa sản phẩm"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
