// End-to-end HTTP/JSON bridge verification for StockFlow Java 17 API.
import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { once } from "node:events";
import { existsSync, rmSync } from "node:fs";
import { createServer } from "node:net";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { setTimeout as pause } from "node:timers/promises";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const classesDir = join(root, "backend", "build", "classes");
const testWorkDir = join(root, "backend", "build", "bridge-test-data");

// Reserve an ephemeral free port
const reservation = createServer();
reservation.listen(0, "127.0.0.1");
await once(reservation, "listening");
const port = reservation.address().port;
await new Promise((done) => reservation.close(done));

rmSync(testWorkDir, { recursive: true, force: true });

const server = spawn(
  "java",
  ["-Dfile.encoding=UTF-8", "-cp", classesDir, "stockflow.app.StockFlowServer", String(port)],
  {
    cwd: root,
    stdio: ["ignore", "pipe", "pipe"],
    env: { ...process.env, STOCKFLOW_WORK_PATH: testWorkDir },
  },
);

let failure;
server.on("error", (err) => {
  failure = err;
});
let logs = "";
server.stdout.on("data", (chunk) => {
  logs += chunk;
});
server.stderr.on("data", (chunk) => {
  logs += chunk;
});

const base = `http://127.0.0.1:${port}`;

async function request(path, body) {
  const response = await fetch(base + path, {
    method: body === undefined ? "GET" : "POST",
    headers: { "Content-Type": "application/json" },
    body,
    signal: AbortSignal.timeout(30_000),
  });
  assert.equal(response.headers.get("X-DSA-Runtime"), "Java");
  return { status: response.status, data: await response.json() };
}

async function app(action, data = {}) {
  const res = await request("/api/app", JSON.stringify({ action, data }));
  assert.equal(res.status, 200, `action ${action} failed: ${JSON.stringify(res.data)}`);
  assert.equal(res.data.ok, true, action);
  return res.data.data;
}

try {
  let ready = false;
  for (let i = 0; i < 80; i++) {
    if (failure) throw failure;
    if (server.exitCode !== null) throw new Error("Server exited early: " + logs);
    try {
      const health = await request("/api/health");
      assert.equal(health.status, 200);
      assert.equal(health.data.language, "Java");
      assert.equal(health.data.app, "StockFlow");
      ready = true;
      break;
    } catch {
      await pause(150);
    }
  }
  assert.ok(ready, "StockFlow Java server did not start: " + logs);

  // 1. Verify /api/modules returns exactly the 4 official members
  const modules = await request("/api/modules");
  assert.equal(modules.status, 200);
  assert.deepEqual(
    modules.data.modules.map((m) => m.id),
    ["m1", "m2", "m3", "m4"],
  );
  assert.deepEqual(
    modules.data.modules.map((m) => m.studentId),
    ["24133903", "25110210", "25110211", "25110244"],
  );

  // 2. Verify /api/demo/:id for all 4 members
  for (const member of modules.data.modules) {
    assert.ok(existsSync(join(root, member.entry)), "Missing demo file: " + member.entry);
    const demo = await request(`/api/demo/${member.id}`, JSON.stringify({}));
    assert.equal(demo.status, 200);
    assert.equal(demo.data.ok, true);
    assert.equal(demo.data.member, member.id);
    assert.ok("result" in demo.data);
  }

  // 3. Health & Dashboard
  const appHealth = await app("health");
  assert.equal(appHealth.productCount, 10000);
  assert.equal(appHealth.avlBalanced, true);
  assert.equal(appHealth.heapValid, true);
  const dashboard = await app("dashboard");
  assert.equal(dashboard.totalProducts, 10000);

  // 4. Product Lookup (Hash Table O(1) + hashValue % capacity == bucketIndex)
  const sampleSku = dashboard.topLowestStock[0].sku;
  const lookup = await app("product_lookup", { sku: sampleSku });
  assert.equal(lookup.product.sku, sampleSku);
  const hashSnap = await app("hash_snapshot", { limit: 12, key: sampleSku });
  assert.equal(
    Number(BigInt(lookup.trace.hashValue) % BigInt(hashSnap.capacity)),
    lookup.trace.bucketIndex,
  );

  // 5. Product Create, Update Price (AVL sync), Delete
  await app("product_create", {
    sku: "SF-BRIDGE-01",
    name: "Sản phẩm kiểm thử API",
    category: "Điện tử",
    price: 350000,
    stock: 15,
    reorderLevel: 5,
  });
  assert.equal((await app("product_lookup", { sku: "SF-BRIDGE-01" })).product.price, 350000);
  await app("product_update", { sku: "SF-BRIDGE-01", price: 9995000 });
  const rangeAfterUpdate = await app("price_range", { minPrice: 9990000, maxPrice: 10000000 });
  assert.ok(rangeAfterUpdate.items.some((p) => p.sku === "SF-BRIDGE-01"));

  // 6. Stock IN, Stock OUT, Undo Stack & Revenue
  const revBefore = (await app("revenue_daily")).summary.totalRevenue;
  await app("stock_in", { sku: "SF-BRIDGE-01", quantity: 5, note: "Bridge IN" });
  await app("stock_out", { sku: "SF-BRIDGE-01", quantity: 2, note: "Bridge OUT" });
  assert.equal((await app("product_lookup", { sku: "SF-BRIDGE-01" })).product.stock, 18);
  const revAfterOut = (await app("revenue_daily")).summary.totalRevenue;
  assert.equal(revAfterOut, revBefore + 2 * 9995000);

  const undoRes = await app("transaction_undo");
  assert.equal(undoRes.product.stock, 20);
  assert.equal((await app("revenue_daily")).summary.totalRevenue, revBefore);

  // 7. Alerts, Top K, Visualizers, Consistency Check, Rehash Demo, Monthly Revenue
  assert.ok((await app("low_stock")).totalAlertCount > 0);
  assert.equal((await app("top_low_stock", { k: 5 })).items.length, 5);
  assert.equal((await app("consistency_check")).consistent, true);
  const rehashDemo = await app("hash_rehash_demo");
  assert.equal(rehashDemo.beforeRehash.capacity, 4);
  assert.equal(rehashDemo.afterRehash.capacity, 11);
  // Isolated Hash Table sandbox triggers rehash without mutating real 10,000 inventory
  const sbReset = await app("hash_sandbox", { op: "reset" });
  assert.equal(sbReset.snapshot.capacity, 4);
  const sbInsert = await app("hash_sandbox", { op: "insert", sku: "SB-TEST-1", name: "Sandbox Item", price: 100000 });
  assert.equal(sbInsert.rehashed, true);
  assert.equal(sbInsert.snapshot.capacity, 11);
  assert.equal((await app("product_lookup", { sku: "SB-TEST-1" })).product, null);
  assert.ok((await app("avl_snapshot", { maxDepth: 4 })).nodes.length > 0);
  assert.ok((await app("heap_snapshot", { maxNodes: 15 })).nodes.length > 0);
  assert.ok((await app("stack_snapshot", { limit: 10 })).items.length > 0);
  assert.ok((await app("revenue_monthly")).series.length > 0);

  // 7b. M1 deep Hash Table benchmark (Linear vs Binary vs Hash Table)
  const m1Bench = await app("hash_benchmark_m1", { sizes: [100, 1000], iterations: 5, warmup: true });
  assert.equal(m1Bench.scalingComparison.length, 2);
  assert.equal(m1Bench.loadFactorImpact.length, 4);
  assert.equal(m1Bench.keyDistributionImpact.length, 3);

  // 8. Benchmark API (all 4 operations)
  for (const operation of ["hash_lookup", "avl_range", "heap_peek", "heap_topk"]) {
    const bench = await app("benchmark_run", {
      operation,
      sizes: [100, 1000],
      iterations: 5,
      warmup: true,
    });
    assert.equal(bench.length, 2);
    assert.equal(bench[0].mode, "live");
  }
  assert.equal((await app("benchmark_history")).length, 8);

  // 9. Error codes (400, 404, 409) & invalid types do not mutate state
  assert.equal((await request("/api/app", JSON.stringify({ action: "unknown_action", data: {} }))).status, 400);
  assert.equal((await request("/api/demo/m1", "{")).status, 400);
  assert.equal((await request("/api/demo/unknown", "{}")).status, 404);
  assert.equal((await request("/api/unknown")).status, 404);
  assert.equal(
    (await request("/api/app", JSON.stringify({ action: "stock_out", data: { sku: "SF-BRIDGE-01", quantity: 99999 } }))).status,
    409,
  );
  assert.equal(
    (await request("/api/app", JSON.stringify({ action: "stock_in", data: { sku: "SF-BRIDGE-01", quantity: 1.5 } }))).status,
    400,
  );

  // 10. Concurrency check (6 parallel stock_in requests must all apply cleanly)
  const stockBeforeParallel = (await app("product_lookup", { sku: "SF-BRIDGE-01" })).product.stock;
  await Promise.all(
    Array.from({ length: 6 }, () => app("stock_in", { sku: "SF-BRIDGE-01", quantity: 1 })),
  );
  assert.equal(
    (await app("product_lookup", { sku: "SF-BRIDGE-01" })).product.stock,
    stockBeforeParallel + 6,
  );

  // 11. Delete & Reset
  await app("product_delete", { sku: "SF-BRIDGE-01" });
  assert.equal((await app("product_lookup", { sku: "SF-BRIDGE-01" })).product, null);
  assert.equal(await app("reset"), true);
  assert.equal((await app("health")).productCount, 10000);

  console.log("PASS: StockFlow Java 17 API bridge, 4 member demos, CRUD, AVL, Heap, Stack Undo, Revenue, Benchmark, and concurrency verified.");
} finally {
  if (server.pid && server.exitCode === null) {
    const closed = once(server, "close");
    server.kill();
    await closed;
  }
  rmSync(testWorkDir, { recursive: true, force: true });
}
