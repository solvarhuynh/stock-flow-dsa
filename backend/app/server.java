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
import java.util.Map;
import java.util.concurrent.Executors;
import stockflow.shared.api_error;
import stockflow.shared.json;

// HTTP API cục bộ dùng HttpServer của JDK.
public class server {
    private static final int MAX_BODY_BYTES = 2 * 1024 * 1024;

    public static void main(String[] args) throws Exception {
        int port = parsePort(args);
        String sampleEnv = System.getenv("STOCKFLOW_SAMPLE_PATH");
        String workEnv = System.getenv("STOCKFLOW_WORK_PATH");
        Path sampleDir = Path.of(sampleEnv != null && !sampleEnv.isBlank() ? sampleEnv : "data/sample");
        Path workDir = Path.of(workEnv != null && !workEnv.isBlank() ? workEnv : "data/local");

        if (sampleEnv == null || sampleEnv.isBlank()) {
            stockflow.shared.data.ensureDefaultSamples();
        }
        inventory inventoryService = new inventory(sampleDir, workDir);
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
            throw new IllegalArgumentException("Usage: server [port]");
        }
        int port = Integer.parseInt(args[0]);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be in range 1..65535");
        }
        return port;
    }

    private static void handleApi(HttpExchange exchange, inventory service) throws IOException {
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
                body.put("modules", demo_cli.getModuleRegistry());
                sendJson(exchange, 200, body);
                return;
            }

            if ("POST".equalsIgnoreCase(method) && "/api/app".equals(path)) {
                String rawBody = readRequestBody(exchange);
                Map<String, Object> req = json.parseObject(rawBody);
                String action = json.requireString(req, "action");
                Object rawData = req.get("data");
                Map<String, Object> data;
                if (rawData == null) {
                    data = Map.of();
                } else if (rawData instanceof Map<?, ?>) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> casted = (Map<String, Object>) rawData;
                    data = casted;
                } else {
                    throw new api_error(400, "Trường 'data' phải là một JSON object.");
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
                Map<String, Object> input = rawBody.isBlank() ? Map.of() : json.parseObject(rawBody);
                Map<String, Object> demoResult = demo_cli.runMemberDemo(id, input);
                Map<String, Object> ok = new LinkedHashMap<>();
                ok.put("ok", true);
                ok.put("member", demo_cli.normalizeMemberId(id));
                ok.put("result", demoResult);
                sendJson(exchange, 200, ok);
                return;
            }

            sendError(exchange, 404, "Endpoint không tồn tại: " + method + " " + path);
        } catch (api_error ex) {
            sendError(exchange, ex.getStatusCode(), ex.getMessage());
        } catch (IllegalArgumentException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (Exception ex) {
            sendError(exchange, 500, "Lỗi hệ thống: " + ex.getMessage());
        }
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) {
                throw new api_error(400, "Kích thước request vượt quá giới hạn 2 MB.");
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
        byte[] bytes = json.stringify(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("X-DSA-Runtime", "Java");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
