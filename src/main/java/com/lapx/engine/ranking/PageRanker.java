package com.lapx.engine.ranking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * MANDATORY FEATURE: Page ranking.
 *
 * Score of a document = total occurrences of all query keywords in it (taken from the inverted index).
 * Documents that contain more of the distinct keywords come first, then the higher score.
 * A max-heap (PriorityQueue) orders the documents; {@link #topK} only keeps k in a min-heap.
 */
public class PageRanker {

    public static final Comparator<RankedDocument> BEST_FIRST =
            Comparator.comparingInt(RankedDocument::matchedTerms)
                    .thenComparingInt(RankedDocument::score)
                    .thenComparing(Comparator.comparingLong(RankedDocument::docId).reversed())
                    .reversed();

    /**
     * @param postingsPerTerm for each query term: docId -> occurrences
     * @return documents ordered best first
     */
    public List<RankedDocument> rank(List<Map<Long, Integer>> postingsPerTerm) {
        PriorityQueue<RankedDocument> maxHeap = new PriorityQueue<>(BEST_FIRST);
        maxHeap.addAll(merge(postingsPerTerm));
        List<RankedDocument> result = new ArrayList<>(maxHeap.size());
        while (!maxHeap.isEmpty()) result.add(maxHeap.poll());
        return result;
    }

    /** Only the k best documents, using a size-k min-heap (O(n log k)). */
    public List<RankedDocument> topK(List<Map<Long, Integer>> postingsPerTerm, int k) {
        PriorityQueue<RankedDocument> minHeap = new PriorityQueue<>(BEST_FIRST.reversed());
        for (RankedDocument d : merge(postingsPerTerm)) {
            minHeap.add(d);
            if (minHeap.size() > k) minHeap.poll();
        }
        List<RankedDocument> result = new ArrayList<>(minHeap);
        result.sort(BEST_FIRST);
        return result;
    }

    private List<RankedDocument> merge(List<Map<Long, Integer>> postingsPerTerm) {
        Map<Long, int[]> acc = new HashMap<>();   // docId -> [score, matchedTerms]
        for (Map<Long, Integer> postings : postingsPerTerm) {
            postings.forEach((docId, tf) -> {
                int[] a = acc.computeIfAbsent(docId, k -> new int[2]);
                a[0] += tf;
                a[1]++;
            });
        }
        List<RankedDocument> docs = new ArrayList<>(acc.size());
        acc.forEach((id, a) -> docs.add(new RankedDocument(id, a[0], a[1])));
        return docs;
    }
}
