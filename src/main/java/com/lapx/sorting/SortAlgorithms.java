package com.lapx.sorting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * OPTIONAL FEATURE: Sorting algorithms, written by hand (not Collections.sort) so the algorithm itself
 * is visible. Merge sort is used for search results (stable: equal prices keep their relevance order).
 */
public final class SortAlgorithms {

    private SortAlgorithms() {}

    /** Stable O(n log n) top-down merge sort. Returns a new sorted list; the input is not modified. */
    public static <T> List<T> mergeSort(List<T> items, Comparator<? super T> cmp) {
        List<T> a = new ArrayList<>(items);
        if (a.size() < 2) return a;
        List<T> buffer = new ArrayList<>(a);
        mergeSort(a, buffer, 0, a.size() - 1, cmp);
        return a;
    }

    private static <T> void mergeSort(List<T> a, List<T> buf, int lo, int hi, Comparator<? super T> cmp) {
        if (lo >= hi) return;
        int mid = (lo + hi) >>> 1;
        mergeSort(a, buf, lo, mid, cmp);
        mergeSort(a, buf, mid + 1, hi, cmp);
        if (cmp.compare(a.get(mid), a.get(mid + 1)) <= 0) return;   // already in order
        for (int k = lo; k <= hi; k++) buf.set(k, a.get(k));
        int i = lo, j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid)                                   a.set(k, buf.get(j++));
            else if (j > hi)                               a.set(k, buf.get(i++));
            else if (cmp.compare(buf.get(j), buf.get(i)) < 0) a.set(k, buf.get(j++));
            else                                           a.set(k, buf.get(i++));   // <= keeps it stable
        }
    }

    /** In-place quick sort (median-of-three pivot, average O(n log n)). Not stable. */
    public static <T> void quickSort(List<T> items, Comparator<? super T> cmp) {
        quickSort(items, 0, items.size() - 1, cmp);
    }

    private static <T> void quickSort(List<T> a, int lo, int hi, Comparator<? super T> cmp) {
        while (lo < hi) {
            int p = partition(a, lo, hi, cmp);
            // recurse into the smaller half, loop on the larger one -> O(log n) stack depth
            if (p - lo < hi - p) { quickSort(a, lo, p - 1, cmp); lo = p + 1; }
            else                 { quickSort(a, p + 1, hi, cmp); hi = p - 1; }
        }
    }

    private static <T> int partition(List<T> a, int lo, int hi, Comparator<? super T> cmp) {
        int mid = (lo + hi) >>> 1;
        if (cmp.compare(a.get(mid), a.get(lo)) < 0) swap(a, mid, lo);
        if (cmp.compare(a.get(hi), a.get(lo)) < 0) swap(a, hi, lo);
        if (cmp.compare(a.get(mid), a.get(hi)) < 0) swap(a, mid, hi);   // median now at hi
        T pivot = a.get(hi);
        int i = lo;
        for (int j = lo; j < hi; j++) {
            if (cmp.compare(a.get(j), pivot) < 0) swap(a, i++, j);
        }
        swap(a, i, hi);
        return i;
    }

    private static <T> void swap(List<T> a, int i, int j) {
        T t = a.get(i);
        a.set(i, a.get(j));
        a.set(j, t);
    }
}
