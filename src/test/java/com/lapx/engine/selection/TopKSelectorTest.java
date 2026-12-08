package com.lapx.engine.selection;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopKSelectorTest {

    @Test
    void heapRemovesInSortedOrder() {
        BinaryHeap<Integer> heap = new BinaryHeap<>(Comparator.naturalOrder());
        for (int x : new int[]{9, 4, 7, 1, 8, 2, 6}) heap.insert(x);
        List<Integer> out = new ArrayList<>();
        while (!heap.isEmpty()) out.add(heap.removeMin());
        assertEquals(List.of(1, 2, 4, 6, 7, 8, 9), out);
    }

    @Test
    void topKMatchesSortingEverything() {
        Random r = new Random(3);
        for (int n : new int[]{0, 1, 5, 100, 5000}) {
            List<Integer> data = new ArrayList<>();
            for (int i = 0; i < n; i++) data.add(r.nextInt(100_000));
            for (int k : new int[]{1, 3, 10}) {
                List<Integer> expected = new ArrayList<>(data);
                expected.sort(Comparator.naturalOrder());
                expected = expected.subList(0, Math.min(k, n));
                assertEquals(expected, TopKSelector.topK(data, k, Comparator.<Integer>naturalOrder()).best());
            }
        }
    }

    @Test
    void usesFarFewerComparisonsThanSorting() {
        Random r = new Random(5);
        List<Integer> data = new ArrayList<>();
        for (int i = 0; i < 6587; i++) data.add(r.nextInt(1_000_000));
        long heapComparisons = TopKSelector.topK(data, 10, Comparator.<Integer>naturalOrder()).comparisons();
        long sortEstimate = Math.round(6587 * (Math.log(6587) / Math.log(2)));
        assertTrue(heapComparisons < sortEstimate / 3, heapComparisons + " vs " + sortEstimate);
    }
}
