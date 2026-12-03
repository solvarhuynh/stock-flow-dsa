package stockflow.app;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.api_error;
import stockflow.shared.json;

public class demo_cli {
    public static void main(String[] args) throws Exception {
        List<String> positional = new ArrayList<>();
        boolean jsonOutput = false;
        for (String arg : args) {
            if (arg.equals("--json")) jsonOutput = true;
            else positional.add(arg);
        }
        if (positional.isEmpty() || positional.get(0).equals("--help")) {
            System.out.println("Cách dùng: npm run demo -- <m1|m2|m3|m4> [input.json] [--json]");
            System.out.println("Mặc định: trình bày từng bước bằng tiếng Việt. --json: xuất dữ liệu thô.");
            System.out.println("Thành viên:");
            System.out.println("  m1 - Huỳnh Trung Nghĩa (24133903): hash & CSV");
            System.out.println("  m2 - Huỳnh Thanh Huy   (25110210): avl & Range Search");
            System.out.println("  m3 - Lê Quang Huy      (25110211): Transactions, Stack Undo & Revenue");
            System.out.println("  m4 - Phùng Anh Khôi    (25110244): heap & Low-Stock Alerts");
            return;
        }
        if (positional.size() > 2 || !List.of("m1", "m2", "m3", "m4").contains(positional.get(0))) {
            throw new IllegalArgumentException("Dùng m1, m2, m3 hoặc m4, kèm tối đa một file input.json và --json.");
        }
        String memberId = positional.get(0);
        Map<String, Object> input = Map.of();
        if (positional.size() == 2) {
            String content = Files.readString(Path.of(positional.get(1)));
            input = json.parseObject(content);
        }
        if (memberId.equals("m1")) stockflow.shared.data.ensureDefaultSamples();
        Map<String, Object> result = runMemberDemo(memberId, input);
        if (jsonOutput) System.out.println(json.stringify(result));
        else console.print(memberId, result);
    }

    public static List<Map<String, Object>> getModuleRegistry() {
        return List.of(
                moduleInfo("m1", "24133903", "Huỳnh Trung Nghĩa",
                        "Sản phẩm, bảng băm và tra cứu SKU",
                        "backend/members/m1-trung-nghia",
                        "backend/members/m1-trung-nghia/demo.java"),
                moduleInfo("m2", "25110210", "Huỳnh Thanh Huy",
                        "AVL, khoảng giá, kiểm tra chỉ mục và đo tìm kiếm",
                        "backend/members/m2-thanh-huy",
                        "backend/members/m2-thanh-huy/demo.java"),
                moduleInfo("m3", "25110211", "Lê Quang Huy",
                        "Nhập xuất, Stack Undo, lịch sử CSV và doanh thu",
                        "backend/members/m3-quang-huy",
                        "backend/members/m3-quang-huy/demo.java"),
                moduleInfo("m4", "25110244", "Phùng Anh Khôi",
                        "Min Heap, cảnh báo, HTTP và tổng quan",
                        "backend/members/m4-anh-khoi",
                        "backend/members/m4-anh-khoi/demo.java")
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
            case "m1" -> stockflow.members.m1.demo.runDemo(input);
            case "m2" -> stockflow.members.m2.demo.runDemo(input);
            case "m3" -> stockflow.members.m3.demo.runDemo(input);
            case "m4" -> stockflow.members.m4.demo.runDemo(input);
            default -> throw new api_error(404, "Không tìm thấy module thành viên: " + id);
        };
    }
}
