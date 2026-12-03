package stockflow.benchmark;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import stockflow.members.m1.hash;
import stockflow.shared.product;

// Duyệt tuyến tính và Merge Sort để đối chiếu với DSA.
public class baseline {
    public static product linearSearchBySku(List<product> list, String sku) {
        String key = hash.normalizeKey(sku);
        for (product p : list) {
            if (p.getSku().equalsIgnoreCase(key)) {
                return p;
            }
        }
        return null;
    }

    public static product linearFindMinStock(List<product> list) {
        product best = null;
        for (product p : list) {
            if (best == null
                    || p.getStock() < best.getStock()
                    || (p.getStock() == best.getStock() && p.getSku().compareTo(best.getSku()) < 0)) {
                best = p;
            }
        }
        return best;
    }

    public static List<product> linearRangeAndMergeSort(List<product> list, long minPrice, long maxPrice) {
        List<product> filtered = new ArrayList<>();
        for (product p : list) {
            if (p.getPrice() >= minPrice && p.getPrice() <= maxPrice) {
                filtered.add(p);
            }
        }
        return mergeSort(filtered, Comparator.comparingLong(product::getPrice).thenComparing(product::getSku));
    }

    public static List<product> sortAndTakeTopK(List<product> list, int k) {
        List<product> sorted = mergeSort(
                new ArrayList<>(list),
                Comparator.comparingInt(product::getStock).thenComparing(product::getSku));
        return sorted.subList(0, Math.min(k, sorted.size()));
    }

    public static List<product> mergeSort(List<product> input, Comparator<product> comparator) {
        if (input.size() <= 1) {
            return input;
        }
        product[] arr = input.toArray(new product[0]);
        product[] aux = new product[arr.length];
        mergeSortRecursive(arr, aux, 0, arr.length - 1, comparator);
        List<product> out = new ArrayList<>(arr.length);
        for (product p : arr) {
            out.add(p);
        }
        return out;
    }

    private static void mergeSortRecursive(
            product[] arr, product[] aux, int left, int right, Comparator<product> cmp) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSortRecursive(arr, aux, left, mid, cmp);
        mergeSortRecursive(arr, aux, mid + 1, right, cmp);
        int i = left;
        int j = mid + 1;
        int k = left;
        while (i <= mid && j <= right) {
            if (cmp.compare(arr[i], arr[j]) <= 0) {
                aux[k++] = arr[i++];
            } else {
                aux[k++] = arr[j++];
            }
        }
        while (i <= mid) aux[k++] = arr[i++];
        while (j <= right) aux[k++] = arr[j++];
        System.arraycopy(aux, left, arr, left, right - left + 1);
    }
}
