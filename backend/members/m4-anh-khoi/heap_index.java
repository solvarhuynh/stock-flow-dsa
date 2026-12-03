package stockflow.members.m4;

import java.util.Arrays;

// Bảng băm phụ: SKU → vị trí trong Min Heap.
final class heap_index {
    private static final class Entry {
        final String key;
        int index;
        Entry next;

        Entry(String key, int index, Entry next) {
            this.key = key;
            this.index = index;
            this.next = next;
        }
    }

    private Entry[] buckets;
    private int count;

    heap_index(int initialCapacity) {
        this.buckets = new Entry[Math.max(8, initialCapacity)];
        this.count = 0;
    }

    private static long hash(String key) {
        long h = 5381L;
        for (int i = 0; i < key.length(); i++) {
            h = ((h << 5) + h) + key.charAt(i);
        }
        return h & 0x7FFFFFFFFFFFFFFFL;
    }

    int size() { return count; }

    void clear() {
        Arrays.fill(buckets, null);
        count = 0;
    }

    int get(String key) {
        int idx = (int) (hash(key) % buckets.length);
        Entry curr = buckets[idx];
        while (curr != null) {
            if (curr.key.equals(key)) {
                return curr.index;
            }
            curr = curr.next;
        }
        return -1;
    }

    void put(String key, int heapIndex) {
        if ((double) (count + 1) / buckets.length > 0.75) {
            rehash(buckets.length * 2 + 1);
        }
        int idx = (int) (hash(key) % buckets.length);
        Entry curr = buckets[idx];
        while (curr != null) {
            if (curr.key.equals(key)) {
                curr.index = heapIndex;
                return;
            }
            curr = curr.next;
        }
        buckets[idx] = new Entry(key, heapIndex, buckets[idx]);
        count++;
    }

    void remove(String key) {
        int idx = (int) (hash(key) % buckets.length);
        Entry prev = null;
        Entry curr = buckets[idx];
        while (curr != null) {
            if (curr.key.equals(key)) {
                if (prev == null) {
                    buckets[idx] = curr.next;
                } else {
                    prev.next = curr.next;
                }
                count--;
                return;
            }
            prev = curr;
            curr = curr.next;
        }
    }

    private void rehash(int newCap) {
        Entry[] old = buckets;
        Entry[] nextBuckets = new Entry[newCap];
        for (Entry head : old) {
            Entry curr = head;
            while (curr != null) {
                Entry next = curr.next;
                int newIdx = (int) (hash(curr.key) % newCap);
                curr.next = nextBuckets[newIdx];
                nextBuckets[newIdx] = curr;
                curr = next;
            }
        }
        buckets = nextBuckets;
    }
}
