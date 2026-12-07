package com.lapx.engine.selection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * FEATURE: Top-K best deals - a binary heap written by hand (Chapter 2, priority queues and heaps).
 *
 * Stored in an array: the children of index i are 2i + 1 and 2i + 2, its parent is (i - 1) / 2.
 * The element that compares smallest under {@code comparator} is always at index 0 (the root).
 *   insert:     add at the end, then sift up    -> O(log n)
 *   removeMin:  move the last element to the root, then sift down -> O(log n)
 *   peek:       read index 0                    -> O(1)
 * Comparisons are counted so the demo can show how much work the heap did.
 */
public class BinaryHeap<T> {

    private final List<T> items = new ArrayList<>();
    private final Comparator<? super T> comparator;
    private long comparisons;

    public BinaryHeap(Comparator<? super T> comparator) {
        this.comparator = comparator;
    }

    public int size() { return items.size(); }

    public boolean isEmpty() { return items.isEmpty(); }

    public long comparisons() { return comparisons; }

    public T peek() {
        if (items.isEmpty()) throw new NoSuchElementException("heap is empty");
        return items.get(0);
    }

    public void insert(T item) {
        items.add(item);
        siftUp(items.size() - 1);
    }

    public T removeMin() {
        if (items.isEmpty()) throw new NoSuchElementException("heap is empty");
        T min = items.get(0);
        T last = items.remove(items.size() - 1);
        if (!items.isEmpty()) {
            items.set(0, last);
            siftDown(0);
        }
        return min;
    }

    /** Moves the element at i up while it is smaller than its parent. */
    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (less(i, parent)) {
                swap(i, parent);
                i = parent;
            } else {
                break;
            }
        }
    }

    /** Moves the element at i down, swapping with its smaller child, until both children are larger. */
    private void siftDown(int i) {
        int n = items.size();
        while (true) {
            int left = 2 * i + 1;
            int right = left + 1;
            int smallest = i;
            if (left < n && less(left, smallest)) smallest = left;
            if (right < n && less(right, smallest)) smallest = right;
            if (smallest == i) return;
            swap(i, smallest);
            i = smallest;
        }
    }

    private boolean less(int a, int b) {
        comparisons++;
        return comparator.compare(items.get(a), items.get(b)) < 0;
    }

    private void swap(int a, int b) {
        T tmp = items.get(a);
        items.set(a, items.get(b));
        items.set(b, tmp);
    }
}
