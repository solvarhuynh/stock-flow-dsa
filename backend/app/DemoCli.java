package stockflow.app;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import stockflow.shared.JsonUtils;

/**
 * CLI entry point to run any member demo (m1, m2, m3, m4) with optional JSON input file.
 */
public class DemoCli {
    public static void main(String[] args) throws Exception {
        stockflow.shared.DataGenerator.ensureDefaultSamples();
        if (args.length == 0) {
            System.out.println("Cách dùng: DemoCli <m1|m2|m3|m4> [input.json]");
            System.out.println("Thành viên:");
            System.out.println("  m1 - Huỳnh Trung Nghĩa (24133903): ProductHashTable & CSV");
            System.out.println("  m2 - Huỳnh Thanh Huy   (25110210): PriceAVLTree & Range Search");
            System.out.println("  m3 - Lê Quang Huy      (25110211): Transactions, Stack Undo & Revenue");
            System.out.println("  m4 - Phùng Anh Khôi    (25110244): StockMinHeap & Low-Stock Alerts");
            return;
        }
        String memberId = args[0];
        Map<String, Object> input = Map.of();
        if (args.length >= 2) {
            String json = Files.readString(Path.of(args[1]));
            input = JsonUtils.parseObject(json);
        }
        Map<String, Object> result = StockFlowServer.runMemberDemo(memberId, input);
        System.out.println(JsonUtils.stringify(result));
    }
}
