import { spawn, spawnSync } from "node:child_process";
import { existsSync, mkdirSync, readdirSync, rmSync, statSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const backendDir = join(root, "backend");
const classesDir = join(backendDir, "build", "classes");
const frontendDir = join(root, "frontend");
const sourceRoots = [
  join(backendDir, "shared"),
  join(backendDir, "members"),
  join(backendDir, "benchmark"),
  join(backendDir, "app"),
  join(backendDir, "tests"),
];

function collectJavaFiles(dir, out = []) {
  if (!existsSync(dir)) return out;
  for (const entry of readdirSync(dir)) {
    const full = join(dir, entry);
    const stat = statSync(full);
    if (stat.isDirectory()) {
      collectJavaFiles(full, out);
    } else if (entry.endsWith(".java")) {
      out.push(full);
    }
  }
  return out;
}

function runSync(cmd, args, options = {}) {
  const res = spawnSync(cmd, args, {
    cwd: root,
    stdio: "inherit",
    shell: process.platform === "win32" && (cmd === "npm" || cmd === "mvn"),
    ...options,
  });
  if (res.error) {
    throw res.error;
  }
  return res.status ?? 0;
}

function checkJava() {
  const jv = spawnSync("java", ["-version"], { encoding: "utf8" });
  const jcv = spawnSync("javac", ["-version"], { encoding: "utf8" });
  if (jv.error || jv.status !== 0 || jcv.error || jcv.status !== 0) {
    console.error("ERROR: Cần cài đặt JDK 17 trở lên (java và javac phải có trong PATH).");
    process.exit(1);
  }
  const versionText = (jv.stderr || jv.stdout || "").trim().split(/\r?\n/)[0];
  console.log("Java detected:", versionText);
}

function buildBackend() {
  checkJava();
  rmSync(classesDir, { recursive: true, force: true });
  mkdirSync(classesDir, { recursive: true });
  const files = [];
  for (const srcRoot of sourceRoots) {
    collectJavaFiles(srcRoot, files);
  }
  if (files.length === 0) {
    console.error("ERROR: Không tìm thấy file .java nào trong backend/.");
    process.exit(1);
  }
  console.log(`Compiling ${files.length} Java 17 source files...`);
  const status = runSync("javac", [
    "--release",
    "17",
    "-encoding",
    "UTF-8",
    "-Xlint:all",
    "-d",
    classesDir,
    ...files,
  ]);
  if (status !== 0) {
    process.exit(status);
  }
  console.log("Backend Java 17 build succeeded ->", classesDir);
}

function ensureBuilt() {
  const serverClass = join(classesDir, "stockflow", "app", "StockFlowServer.class");
  if (!existsSync(serverClass)) {
    buildBackend();
  }
}

function setup() {
  checkJava();
  const mvn = spawnSync("mvn", ["-version"], { encoding: "utf8", shell: process.platform === "win32" });
  if (mvn.status === 0) {
    console.log("Maven detected (optional):", (mvn.stdout || "").trim().split(/\r?\n/)[0]);
  } else {
    console.log("Maven không có sẵn — dùng trực tiếp javac --release 17 (không cần tải JAR ngoài).");
  }
  buildBackend();
  if (existsSync(join(frontendDir, "package.json"))) {
    console.log("Installing frontend dependencies...");
    const status = runSync("npm", ["--prefix", "frontend", "install"]);
    if (status !== 0) process.exit(status);
  } else {
    console.warn("WARNING: Không tìm thấy thư mục frontend/. Chỉ thiết lập backend Java.");
  }
  console.log("StockFlow setup completed.");
}

function startBackend(portArg) {
  ensureBuilt();
  const args = ["-Dfile.encoding=UTF-8", "-cp", classesDir, "stockflow.app.StockFlowServer"];
  if (portArg) args.push(portArg);
  const child = spawn("java", args, { cwd: root, stdio: "inherit" });
  child.on("exit", (code) => process.exit(code ?? 0));
}

function runTests() {
  buildBackend();
  const status = runSync("java", [
    "-Dfile.encoding=UTF-8",
    "-cp",
    classesDir,
    "stockflow.tests.TestRunner",
  ]);
  process.exit(status);
}

function runBenchmark(target) {
  buildBackend();
  const mainClass = target === "m1"
    ? "stockflow.members.m1.HashBenchmark"
    : "stockflow.benchmark.BenchmarkCli";
  const status = runSync("java", [
    "-Dfile.encoding=UTF-8",
    "-cp",
    classesDir,
    mainClass,
  ]);
  process.exit(status);
}

function runDemo(demoArgs) {
  buildBackend();
  const status = runSync("java", [
    "-Dfile.encoding=UTF-8",
    "-cp",
    classesDir,
    "stockflow.app.DemoCli",
    ...demoArgs,
  ]);
  process.exit(status);
}

async function waitForHealth(port, timeoutMs = 15000) {
  const deadline = Date.now() + timeoutMs;
  while (Date.now() < deadline) {
    try {
      const res = await fetch(`http://127.0.0.1:${port}/api/health`);
      if (res.ok) return true;
    } catch {
      // retry
    }
    await new Promise((r) => setTimeout(r, 200));
  }
  return false;
}

async function runDev() {
  if (!existsSync(join(frontendDir, "package.json"))) {
    console.error("ERROR: Thiếu thư mục frontend/. Chạy 'npm run backend:start' nếu chỉ muốn chạy backend.");
    process.exit(1);
  }
  if (!existsSync(join(frontendDir, "node_modules"))) {
    console.log("Chưa cài frontend/node_modules. Đang chạy npm install...");
    const installCode = runSync("npm", ["--prefix", "frontend", "install"]);
    if (installCode !== 0) process.exit(installCode);
  }

  buildBackend();
  const port = process.env.PORT || "8080";
  console.log(`Starting StockFlow Java 17 API on http://127.0.0.1:${port} ...`);
  const backend = spawn(
    "java",
    ["-Dfile.encoding=UTF-8", "-cp", classesDir, "stockflow.app.StockFlowServer", port],
    { cwd: root, stdio: "inherit" },
  );

  let frontend = null;
  const shutdown = () => {
    if (frontend && !frontend.killed) frontend.kill();
    if (backend && !backend.killed) backend.kill();
  };
  process.on("SIGINT", () => {
    shutdown();
    process.exit(0);
  });
  process.on("SIGTERM", () => {
    shutdown();
    process.exit(0);
  });

  backend.on("exit", (code) => {
    if (code && code !== 0) {
      console.error(`Backend dừng bất ngờ với mã lỗi ${code} (có thể cổng ${port} đang bị chiếm).`);
      shutdown();
      process.exit(code);
    }
  });

  const healthy = await waitForHealth(port);
  if (!healthy) {
    console.error(`Backend không phản hồi /api/health trên cổng ${port}.`);
    shutdown();
    process.exit(1);
  }

  console.log("Starting StockFlow React Frontend (Vite)...");
  frontend = spawn("npm", ["--prefix", "frontend", "run", "dev"], {
    cwd: root,
    stdio: "inherit",
    shell: process.platform === "win32",
  });
  frontend.on("exit", (code) => {
    shutdown();
    process.exit(code ?? 0);
  });
}

const [command, ...rest] = process.argv.slice(2);

switch (command) {
  case "setup":
    setup();
    break;
  case "build":
    buildBackend();
    break;
  case "start":
    startBackend(rest[0]);
    break;
  case "test":
    runTests();
    break;
  case "data":
    buildBackend();
    process.exit(runSync("java", ["-Dfile.encoding=UTF-8", "-cp", classesDir,
      "stockflow.shared.DataGenerator", "--vietnamese", rest[0] || "backend/data/sample"]));
    break;
  case "benchmark":
    runBenchmark(rest[0]);
    break;
  case "demo":
    runDemo(rest);
    break;
  case "dev":
    await runDev();
    break;
  default:
    console.log("Usage: node scripts/stockflow.mjs <setup|build|start|test|data|benchmark|demo|dev>");
    process.exit(1);
}
