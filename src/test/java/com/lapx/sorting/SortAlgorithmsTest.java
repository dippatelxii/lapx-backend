package com.lapx.sorting;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortAlgorithmsTest {

    @Test
    void mergeAndQuickSortMatchJdkSort() {
        Random r = new Random(42);
        for (int n : new int[]{0, 1, 2, 7, 100, 1000}) {
            List<Integer> data = new ArrayList<>();
            for (int i = 0; i < n; i++) data.add(r.nextInt(50));
            List<Integer> expected = new ArrayList<>(data);
            expected.sort(Comparator.naturalOrder());

            assertEquals(expected, SortAlgorithms.mergeSort(data, Comparator.naturalOrder()));
            List<Integer> q = new ArrayList<>(data);
            SortAlgorithms.quickSort(q, Comparator.naturalOrder());
            assertEquals(expected, q);
        }
    }

    @Test
    void mergeSortIsStable() {
        record Item(int price, String name) {}
        List<Item> items = List.of(new Item(500, "a"), new Item(300, "b"), new Item(500, "c"), new Item(300, "d"));
        List<Item> sorted = SortAlgorithms.mergeSort(items, Comparator.comparingInt(Item::price));
        assertEquals(List.of("b", "d", "a", "c"), sorted.stream().map(Item::name).toList());
    }
}
