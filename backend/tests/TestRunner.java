package stockflow.tests;

import stockflow.members.m1.M1Test;
import stockflow.members.m2.M2Test;
import stockflow.members.m3.M3Test;
import stockflow.members.m4.M4Test;

/**
 * Runs all 4 member unit test suites plus IntegrationTest.
 */
public class TestRunner {
    public static void main(String[] args) throws Exception {
        stockflow.shared.DataGenerator.ensureDefaultSamples();
        int total = DataGeneratorTest.runAll();
        System.out.println("[PASS] DataGeneratorTest (Tiếng Việt, seed và tồn kho): " + total + " test");

        int m1 = M1Test.runAll();
        System.out.println("[PASS] M1 (Huỳnh Trung Nghĩa - HashTable & CSV): " + m1 + " tests");
        total += m1;

        int m2 = M2Test.runAll();
        System.out.println("[PASS] M2 (Huỳnh Thanh Huy - PriceAVLTree): " + m2 + " tests");
        total += m2;

        int m3 = M3Test.runAll();
        System.out.println("[PASS] M3 (Lê Quang Huy - Stack, Transactions & Revenue): " + m3 + " tests");
        total += m3;

        int m4 = M4Test.runAll();
        System.out.println("[PASS] M4 (Phùng Anh Khôi - StockMinHeap & Alerts): " + m4 + " tests");
        total += m4;

        int it = IntegrationTest.runAll();
        System.out.println("[PASS] IntegrationTest (Sync, Undo, Persistence): " + it + " tests");
        total += it;

        System.out.println("====================================================");
        System.out.println("ALL STOCKFLOW JAVA TESTS PASSED: " + total + " tests.");
    }
}
