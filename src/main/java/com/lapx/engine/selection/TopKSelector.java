package com.lapx.engine.selection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * FEATURE: Top-K best deals - the selection problem (Chapters 2 and 4) solved with a size-k heap.
 *
 * Keep a min-heap of the k best items seen so far; its root is the WORST of those k.
 * For each new item: if the heap has fewer than k items, insert it; otherwise, if it beats the root,
 * remove the root and insert the new item. Each step is O(log k), so the whole scan is O(n log k)
 * instead of O(n log n) for sorting everything - for k = 10 and n = 6,587 that is far less work.
 */
public final class TopKSelector {

    private TopKSelector() {}

    /** The k best items, best first, and the number of comparisons the heap made. */
    public record Result<T>(List<T> best, long comparisons) {}

    /**
     * @param better orders items from best to worst (negative when the first argument is better)
     */
    public static <T> Result<T> topK(Iterable<T> items, int k, Comparator<? super T> better) {
        if (k <= 0) return new Result<>(List.of(), 0);
        // Root = worst of the kept items, so the heap orders by "worse first".
        BinaryHeap<T> heap = new BinaryHeap<>(better.reversed());
        long extra = 0;
        for (T item : items) {
            if (heap.size() < k) {
                heap.insert(item);
            } else {
                extra++;
                if (better.compare(item, heap.peek()) < 0) {   // beats the worst kept item
                    heap.removeMin();
                    heap.insert(item);
                }
            }
        }
        List<T> best = new ArrayList<>(heap.size());
        while (!heap.isEmpty()) best.add(heap.removeMin());   // comes out worst first
        Collections.reverse(best);
        return new Result<>(best, heap.comparisons() + extra);
    }
}
