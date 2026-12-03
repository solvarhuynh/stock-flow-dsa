package stockflow.app;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import stockflow.members.m1.M1Demo;
import stockflow.members.m2.M2Demo;
import stockflow.members.m3.M3Demo;
import stockflow.members.m4.InventoryService;
import stockflow.members.m4.M4Demo;
import stockflow.shared.ApiException;
import stockflow.shared.JsonUtils;

/**
 * StockFlow HTTP/JSON API Server powered by JDK HttpServer (Java 17).
 * Default bind: 127.0.0.1:8080 (port override via CLI arg).
 *
 * Endpoints:
 * - GET  /api/health
 * - GET  /api/modules
 * - POST /api/demo/:id
 * - POST /api/app
 */
public class StockFlowServer {
    private static final int MAX_BODY_BYTES = 2 * 1024 * 1024;

    public static List<Map<String, Object>> getModuleRegistry() {
        return List.of(
                moduleInfo("m1", "24133903", "Huỳnh Trung Nghĩa",
                        "Core Product Management, Data Consistency & Performance Optimization",
                        "backend/members/m1-trung-nghia",
                        "backend/members/m1-trung-nghia/M1Demo.java"),
                moduleInfo("m2", "25110210", "Huỳnh Thanh Huy",
                        "Search Engine & AVL Tree",
                        "backend/members/m2-thanh-huy",
                        "backend/members/m2-thanh-huy/M2Demo.java"),
                moduleInfo("m3", "25110211", "Lê Quang Huy",
                        "Inventory Transactions & Stack",
                        "backend/members/m3-quang-huy",
                        "backend/members/m3-quang-huy/M3Demo.java"),
                moduleInfo("m4", "25110244", "Phùng Anh Khôi",
                        "Stock Alerts, Min Heap & Integration",
                        "backend/members/m4-anh-khoi",
                        "backend/members/m4-anh-khoi/M4Demo.java")
        );
    }

    private static Map<String, Object> moduleInfo(
            String id, String studentId, String name, String responsibility, String folder, String entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("studentId", studentId);
        map.put("name", name);
        map.put("responsibility", responsibility);
        map.put("folder", folder);
        map.put("entry", entry);
        return map;
    }

    public static void main(String[] args) throws Exception {
        int port = parsePort(args);
        String sampleEnv = System.getenv("STOCKFLOW_SAMPLE_PATH");
        String workEnv = System.getenv("STOCKFLOW_WORK_PATH");
        Path sampleDir = Path.of(sampleEnv != null && !sampleEnv.isBlank() ? sampleEnv : "backend/data/sample");
        Path workDir = Path.of(workEnv != null && !workEnv.isBlank() ? workEnv : "backend/data/local");

        if (sampleEnv == null || sampleEnv.isBlank()) {
            stockflow.shared.DataGenerator.ensureDefaultSamples();
        }
        InventoryService inventoryService = new InventoryService(sampleDir, workDir);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        server.createContext("/api/", exchange -> handleApi(exchange, inventoryService));
        server.start();
        System.out.println("StockFlow Java 17 API listening at http://127.0.0.1:" + port);
    }

    private static int parsePort(String[] args) {
        if (args.length == 0) {
            return 8080;
        }
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: StockFlowServer [port]");
        }
        int port = Integer.parseInt(args[0]);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be in range 1..65535");
        }
        return port;
    }

    private static void handleApi(HttpExchange exchange, InventoryService service) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendOptions(exchange);
                return;
            }

            if ("GET".equalsIgnoreCase(method) && "/api/health".equals(path)) {
                Map<String, Object> health = new LinkedHashMap<>();
                health.put("ok", true);
                health.put("app", "StockFlow");
                health.put("language", "Java");
                health.put("runtime", "Java 17");
                health.put("stage", "live");
                sendJson(exchange, 200, health);
                return;
            }

            if ("GET".equalsIgnoreCase(method) && "/api/modules".equals(path)) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("ok", true);
                body.put("modules", getModuleRegistry());
                sendJson(exchange, 200, body);
                return;
            }

            if ("POST".equalsIgnoreCase(method) && "/api/app".equals(path)) {
                String rawBody = readRequestBody(exchange);
                Map<String, Object> req = JsonUtils.parseObject(rawBody);
                String action = JsonUtils.requireString(req, "action");
                Object rawData = req.get("data");
                Map<String, Object> data;
                if (rawData == null) {
                    data = Map.of();
                } else if (rawData instanceof Map<?, ?>) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> casted = (Map<String, Object>) rawData;
                    data = casted;
                } else {
                    throw new ApiException(400, "Trường 'data' phải là một JSON object.");
                }
                Object result = service.dispatch(action, data);
                Map<String, Object> ok = new LinkedHashMap<>();
                ok.put("ok", true);
                ok.put("data", result);
                sendJson(exchange, 200, ok);
                return;
            }

            if ("POST".equalsIgnoreCase(method) && path.startsWith("/api/demo/")) {
                String id = path.substring("/api/demo/".length()).trim().toLowerCase();
                String rawBody = readRequestBody(exchange);
                Map<String, Object> input = rawBody.isBlank() ? Map.of() : JsonUtils.parseObject(rawBody);
                Map<String, Object> demoResult = runMemberDemo(id, input);
                Map<String, Object> ok = new LinkedHashMap<>();
                ok.put("ok", true);
                ok.put("member", normalizeMemberId(id));
                ok.put("result", demoResult);
                sendJson(exchange, 200, ok);
                return;
            }

            sendError(exchange, 404, "Endpoint không tồn tại: " + method + " " + path);
        } catch (ApiException ex) {
            sendError(exchange, ex.getStatusCode(), ex.getMessage());
        } catch (IllegalArgumentException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (Exception ex) {
            sendError(exchange, 500, "Lỗi hệ thống: " + ex.getMessage());
        }
    }

    public static String normalizeMemberId(String raw) {
        return switch (raw.toLowerCase()) {
            case "m1", "m1-trung-nghia" -> "m1";
            case "m2", "m2-thanh-huy" -> "m2";
            case "m3", "m3-quang-huy" -> "m3";
            case "m4", "m4-anh-khoi" -> "m4";
            default -> raw;
        };
    }

    public static Map<String, Object> runMemberDemo(String id, Map<String, Object> input) throws Exception {
        return switch (normalizeMemberId(id)) {
            case "m1" -> M1Demo.runDemo(input);
            case "m2" -> M2Demo.runDemo(input);
            case "m3" -> M3Demo.runDemo(input);
            case "m4" -> M4Demo.runDemo(input);
            default -> throw new ApiException(404, "Không tìm thấy module thành viên: " + id);
        };
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) {
                throw new ApiException(400, "Kích thước request vượt quá giới hạn 2 MB.");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private static void sendOptions(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.getResponseHeaders().set("X-DSA-Runtime", "Java");
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    private static void sendError(HttpExchange exchange, int status, String message) throws IOException {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("code", status);
        err.put("message", message == null ? "Lỗi không xác định." : message);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("error", err);
        sendJson(exchange, status, body);
    }

    private static void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonUtils.stringify(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("X-DSA-Runtime", "Java");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
