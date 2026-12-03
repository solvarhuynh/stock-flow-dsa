/**
 * Shared TypeScript contracts for StockFlow — Inventory Management System.
 * Matches the Java 17 StockFlowServer HTTP/JSON API.
 */

export type StockStatus = "in_stock" | "low_stock" | "out_of_stock";
export type TransactionType = "IN" | "OUT";
export type TransactionStatus = "ACTIVE" | "UNDONE";

export interface Product {
  sku: string;
  name: string;
  category: string;
  price: number;
  stock: number;
  reorderLevel: number;
  status: StockStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ProductListResponse {
  items: Product[];
  total: number;
  categories: string[];
}

export interface Transaction {
  id: string;
  sku: string;
  productName: string;
  type: TransactionType;
  quantity: number;
  unitPrice: number;
  totalAmount: number;
  stockBefore: number;
  stockAfter: number;
  createdAt: string;
  note: string;
  status: TransactionStatus;
}

export interface TransactionHistoryResponse {
  total: number;
  filteredCount: number;
  undoStackSize: number;
  topUndoable: Transaction | null;
  items: Transaction[];
}

export interface LookupTrace {
  input: string;
  hashValue: string;
  bucketIndex: number;
  bucketSize: number;
  comparisons: number;
  elapsedMs: number;
  complexity: string;
  found: boolean;
}

export interface PriceRangeResponse {
  minPrice: number;
  maxPrice: number;
  totalMatches: number;
  visitedNodes: number;
  totalNodes: number;
  elapsedMs: number;
  complexity: string;
  items: Product[];
}

export interface LowStockAlertsResponse {
  outOfStockCount: number;
  lowStockCount: number;
  totalAlertCount: number;
  outOfStock: Product[];
  lowStock: Product[];
  alerts: Product[];
}

export interface TopLowStockResponse {
  k: number;
  heapSize: number;
  items: Product[];
}

export interface RevenueSummary {
  totalRevenue: number;
  totalInQuantity: number;
  totalOutQuantity: number;
  totalTransactions: number;
  activeTransactions: number;
  activeInTransactions: number;
  activeOutTransactions: number;
  undoneTransactions: number;
  totalInventoryValue: number;
  note: string;
}

export interface RevenuePeriodPoint {
  period: string;
  revenue: number;
  totalInQuantity: number;
  totalOutQuantity: number;
  inTransactions: number;
  outTransactions: number;
  totalTransactions: number;
  undoneTransactions: number;
}

export interface RevenueReportResponse {
  granularity: "daily" | "monthly";
  summary: RevenueSummary;
  series: RevenuePeriodPoint[];
}

export interface DashboardSummary {
  totalProducts: number;
  totalStock: number;
  lowStockCount: number;
  outOfStockCount: number;
  totalRevenue: number;
  totalInventoryValue: number;
  totalTransactions: number;
  totalInQuantity: number;
  totalOutQuantity: number;
  dsaHealth: {
    hashKeys: number;
    hashCapacity: number;
    hashLoadFactor: number;
    hashCollisions: number;
    avlNodes: number;
    avlHeight: number;
    heapNodes: number;
    heapMinSku: string;
    heapMinStock: number;
    stackSize: number;
  };
  recentTransactions: Transaction[];
  topLowestStock: Product[];
}

export interface HashBucketEntry {
  sku: string;
  name: string;
  price: number;
  stock: number;
}

export interface HashBucketView {
  index: number;
  collision: boolean;
  entries: HashBucketEntry[];
}

export interface HashSnapshot {
  size: number;
  capacity: number;
  loadFactor: number;
  loadFactorThreshold: number;
  usedBuckets: number;
  collisionBuckets: number;
  collisionEntries: number;
  maxChainLength: number;
  rehashCount: number;
  focusBucket: number;
  buckets: HashBucketView[];
}

export interface AvlNodeView {
  id: string;
  parentId: string | null;
  side: "root" | "left" | "right";
  depth: number;
  position: number;
  sku: string;
  name: string;
  price: number;
  height: number;
  balanceFactor: number;
  inRange: boolean;
}

export interface AvlSnapshot {
  size: number;
  height: number;
  isBalanced: boolean;
  rotations: {
    LL: number;
    RR: number;
    LR: number;
    RL: number;
  };
  maxDepthShown: number;
  nodes: AvlNodeView[];
}

export interface HeapNodeView {
  index: number;
  sku: string;
  name: string;
  stock: number;
  reorderLevel: number;
  status: StockStatus;
  price: number;
}

export interface HeapSnapshot {
  size: number;
  isValid: boolean;
  minProduct: Product | null;
  nodes: HeapNodeView[];
}

export interface StackItemView extends Transaction {
  stackPosition: number;
  isTop: boolean;
}

export interface StackSnapshot {
  size: number;
  isEmpty: boolean;
  top: Transaction | null;
  items: StackItemView[];
}

export type BenchmarkOperation = "hash_lookup" | "avl_range" | "heap_peek" | "heap_topk";

export interface BenchmarkPoint {
  operation: BenchmarkOperation;
  datasetSize: number;
  iterations: number;
  dsaMeanMs: number;
  baselineMeanMs: number;
  medianMs: number;
  p95Ms: number;
  buildTimeMs: number;
  updateTimeMs: number;
  speedup: number;
  dsaComplexity: string;
  baselineComplexity: string;
  measuredAt: string;
  mode: "live";
}

export interface OperationLogEntry {
  id: string;
  at: string;
  level: "info" | "success" | "warning" | "error";
  source: string;
  message: string;
}

export interface HealthStatus {
  mode: string;
  runtime: string;
  app: string;
  lastLoadAt: string;
  productCount: number;
  transactionCount: number;
  undoStackSize: number;
  avlBalanced: boolean;
  heapValid: boolean;
  latencyMs?: number;
}

export interface ModuleMember {
  id: string;
  studentId: string;
  name: string;
  responsibility: string;
  folder: string;
  entry: string;
}
