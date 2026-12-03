import type {
  AvlSnapshot,
  BenchmarkOperation,
  BenchmarkPoint,
  ConsistencyReport,
  DashboardSummary,
  HashSandboxResponse,
  HashSnapshot,
  HealthStatus,
  HeapSnapshot,
  LookupTrace,
  LowStockAlertsResponse,
  M1HashBenchmarkReport,
  ModuleMember,
  OperationLogEntry,
  PriceRangeResponse,
  Product,
  ProductListResponse,
  RehashDemoResponse,
  RevenueReportResponse,
  StackSnapshot,
  TopLowStockResponse,
  Transaction,
  TransactionHistoryResponse,
} from "@/core/types";

async function call<T>(action: string, data: object = {}, signal?: AbortSignal): Promise<T> {
  let response: Response;
  try {
    response = await fetch("/api/app", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ action, data }),
      signal: signal
        ? AbortSignal.any([signal, AbortSignal.timeout(60_000)])
        : AbortSignal.timeout(60_000),
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError") throw error;
    throw new Error("Không kết nối được máy chủ Java StockFlow. Vui lòng kiểm tra backend.");
  }
  const body = (await response.json()) as {
    ok: boolean;
    data?: T;
    error?: { message?: string };
  };
  if (!response.ok || !body.ok) {
    throw new Error(body.error?.message ?? "Không thể xử lý yêu cầu.");
  }
  return body.data as T;
}

export const inventoryApi = {
  getDashboard: () => call<DashboardSummary>("dashboard"),

  getProducts: (params: {
    category?: string;
    status?: string;
    keyword?: string;
    page?: number;
    pageSize?: number;
  } = {}) => call<ProductListResponse>("products", params),

  lookupProduct: (sku: string) =>
    call<{ product: Product | null; trace: LookupTrace }>("product_lookup", { sku }),

  getProductDetail: (sku: string) =>
    call<{ product: Product; transactions: Transaction[] }>("product_detail", { sku }),

  createProduct: (payload: {
    sku: string;
    name: string;
    category: string;
    price: number;
    stock: number;
    reorderLevel: number;
  }) => call<Product>("product_create", payload),

  updateProduct: (payload: {
    sku: string;
    name?: string;
    category?: string;
    price?: number;
    reorderLevel?: number;
  }) => call<Product>("product_update", payload),

  deleteProduct: (sku: string) =>
    call<{ deleted: boolean; sku: string }>("product_delete", { sku }),

  searchByPriceRange: (minPrice: number, maxPrice: number, limit = 500) =>
    call<PriceRangeResponse>("price_range", { minPrice, maxPrice, limit }),
};

export const transactionApi = {
  stockIn: (payload: { sku: string; quantity: number; note?: string }) =>
    call<{ product: Product; transaction: Transaction; undoStackSize: number }>("stock_in", payload),

  stockOut: (payload: { sku: string; quantity: number; note?: string }) =>
    call<{ product: Product; transaction: Transaction; undoStackSize: number }>("stock_out", payload),

  getHistory: (params: {
    sku?: string;
    type?: string;
    status?: string;
    limit?: number;
  } = {}) => call<TransactionHistoryResponse>("transaction_history", params),

  undoLatest: (expectedId?: string) =>
    call<{ undoneTransaction: Transaction; product: Product; undoStackSize: number }>(
      "transaction_undo",
      { expectedId },
    ),
};

export const alertApi = {
  getLowStockAlerts: () => call<LowStockAlertsResponse>("low_stock"),
  getTopLowStock: (k = 10) => call<TopLowStockResponse>("top_low_stock", { k }),
};

export const reportApi = {
  getDailyRevenue: () => call<RevenueReportResponse>("revenue_daily"),
  getMonthlyRevenue: () => call<RevenueReportResponse>("revenue_monthly"),
};

export const visualizerApi = {
  getHashSnapshot: (limit = 24, key = "") =>
    call<HashSnapshot>("hash_snapshot", { limit, key }),
  getHashRehashDemo: () =>
    call<RehashDemoResponse>("hash_rehash_demo"),
  runHashSandbox: (payload: { op: "snapshot" | "insert" | "search" | "delete" | "reset"; sku?: string; name?: string; price?: number }) =>
    call<HashSandboxResponse>("hash_sandbox", payload),
  getAvlSnapshot: (maxDepth = 4, minPrice?: number, maxPrice?: number) =>
    call<AvlSnapshot>("avl_snapshot", {
      maxDepth,
      ...(minPrice !== undefined ? { minPrice } : {}),
      ...(maxPrice !== undefined ? { maxPrice } : {}),
    }),
  getHeapSnapshot: (maxNodes = 15) =>
    call<HeapSnapshot>("heap_snapshot", { maxNodes }),
  getStackSnapshot: (limit = 15) =>
    call<StackSnapshot>("stack_snapshot", { limit }),
};

function download(contents: string, name: string, type: string) {
  const url = URL.createObjectURL(new Blob([contents], { type }));
  const link = document.createElement("a");
  link.href = url;
  link.download = name;
  link.click();
  URL.revokeObjectURL(url);
}

export const benchmarkApi = {
  run: (
    payload: {
      operation: BenchmarkOperation;
      sizes: number[];
      iterations: number;
      warmup: boolean;
    },
    signal?: AbortSignal,
  ) => call<BenchmarkPoint[]>("benchmark_run", payload, signal),

  runM1HashSuite: (payload: { sizes?: number[]; iterations?: number; warmup?: boolean } = {}) =>
    call<M1HashBenchmarkReport>("hash_benchmark_m1", payload),

  getHistory: () => call<BenchmarkPoint[]>("benchmark_history"),

  export: async (format: "csv" | "json") => {
    const rows = await call<BenchmarkPoint[]>("benchmark_history");
    if (format === "json") {
      const contents = JSON.stringify(rows, null, 2);
      download(contents, "stockflow-benchmark.json", "application/json");
      return contents;
    }
    const header =
      "measuredAt,operation,datasetSize,iterations,dsaMeanMs,baselineMeanMs,speedup,buildTimeMs,updateTimeMs";
    const contents = [
      header,
      ...rows.map((r) =>
        [
          r.measuredAt,
          r.operation,
          r.datasetSize,
          r.iterations,
          r.dsaMeanMs,
          r.baselineMeanMs,
          r.speedup,
          r.buildTimeMs,
          r.updateTimeMs,
        ].join(","),
      ),
    ].join("\n");
    download(contents, "stockflow-benchmark.csv", "text/csv;charset=utf-8");
    return contents;
  },
};

export const systemApi = {
  getHealth: async () => {
    const start = performance.now();
    const health = await call<HealthStatus>("health");
    return { ...health, latencyMs: Number((performance.now() - start).toFixed(2)) };
  },
  resetData: () => call<boolean>("reset"),
  checkConsistency: () => call<ConsistencyReport>("consistency_check"),
  ping: async () => {
    const start = performance.now();
    await call<{ ok: boolean }>("ping");
    return { ok: true, latencyMs: Number((performance.now() - start).toFixed(2)) };
  },
  getLogs: () => call<OperationLogEntry[]>("logs"),
  getModules: async (): Promise<ModuleMember[]> => {
    const res = await fetch("/api/modules");
    const body = (await res.json()) as { ok: boolean; modules?: ModuleMember[] };
    if (!res.ok || !body.ok) throw new Error("Không tải được danh sách thành viên.");
    return body.modules ?? [];
  },
  runMemberDemo: async (memberId: string, payload: object = {}) => {
    const res = await fetch(`/api/demo/${memberId}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    const body = (await res.json()) as { ok: boolean; member?: string; result?: unknown; error?: { message?: string } };
    if (!res.ok || !body.ok) {
      throw new Error(body.error?.message ?? "Chạy demo thất bại.");
    }
    return body.result;
  },
};
