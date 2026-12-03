package stockflow.members.m3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.Transaction;

/**
 * Custom singly-linked LIFO Stack for Undo of inventory transactions.
 * All core operations (push, pop, peek, isEmpty, size) run in O(1) time.
 * Built without java.util.Stack or java.util.ArrayDeque.
 *
 * Member: M3 - Le Quang Huy (25110211)
 */
public class TransactionStack {
    private static final class Node {
        final Transaction data;
        final Node next;

        Node(Transaction data, Node next) {
            this.data = data;
            this.next = next;
        }
    }

    private Node top;
    private int size;

    public void push(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Giao dịch không được null.");
        }
        top = new Node(transaction, top);
        size++;
    }

    public Transaction pop() {
        if (top == null) {
            return null;
        }
        Transaction item = top.data;
        top = top.next;
        size--;
        return item;
    }

    public Transaction peek() {
        return top == null ? null : top.data;
    }

    public boolean isEmpty() {
        return top == null;
    }

    public int size() {
        return size;
    }

    public void clear() {
        top = null;
        size = 0;
    }

    /**
     * Returns top-to-bottom view of up to limit transactions without modifying the stack.
     */
    public List<Transaction> toList(int limit) {
        int safeLimit = Math.max(0, limit);
        List<Transaction> result = new ArrayList<>();
        Node current = top;
        while (current != null && result.size() < safeLimit) {
            result.add(current.data);
            current = current.next;
        }
        return result;
    }

    public Map<String, Object> getSnapshot(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        List<Map<String, Object>> items = new ArrayList<>();
        Node current = top;
        int pos = 0;
        while (current != null && pos < safeLimit) {
            Map<String, Object> row = new LinkedHashMap<>(current.data.toMap());
            row.put("stackPosition", pos);
            row.put("isTop", pos == 0);
            items.add(row);
            current = current.next;
            pos++;
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("size", size);
        snapshot.put("isEmpty", isEmpty());
        snapshot.put("top", top == null ? null : top.data.toMap());
        snapshot.put("items", items);
        return snapshot;
    }
}
