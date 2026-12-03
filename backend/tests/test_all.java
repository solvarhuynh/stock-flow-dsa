package stockflow.tests;

public class test_all {
    public static void main(String[] args) throws Exception {
        stockflow.shared.data.ensureDefaultSamples();
        int total = data_test.runAll();
        System.out.println("[PASS] data_test (Tiếng Việt, seed và tồn kho): " + total + " test");
        int m1 = stockflow.members.m1.test.runAll();
        System.out.println("[PASS] M1 (Huỳnh Trung Nghĩa - HashTable & CSV): " + m1 + " tests");
        total += m1;
        int m2 = stockflow.members.m2.test.runAll();
        System.out.println("[PASS] M2 (Huỳnh Thanh Huy - AVL & kiểm tra chỉ mục): " + m2 + " tests");
        total += m2;
        int m3 = stockflow.members.m3.test.runAll();
        System.out.println("[PASS] M3 (Lê Quang Huy - Stack, Transactions & Revenue): " + m3 + " tests");
        total += m3;
        int m4 = stockflow.members.m4.test.runAll();
        System.out.println("[PASS] M4 (Phùng Anh Khôi - heap & Alerts): " + m4 + " tests");
        total += m4;
        int it = integration.runAll();
        System.out.println("[PASS] integration (Sync, Undo, Persistence): " + it + " tests");
        total += it;
        System.out.println("====================================================");
        System.out.println("ALL STOCKFLOW JAVA TESTS PASSED: " + total + " tests.");
    }
}
