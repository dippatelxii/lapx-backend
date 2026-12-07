package com.lapx.engine.matching;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * FEATURE: Same-laptop matching with the Longest Common Subsequence (Chapter 5, dynamic programming).
 *
 * Two retailers describe the same laptop with different titles, but the important words
 * (brand, series, CPU, RAM, storage) appear in the same order. LCS finds the longest sequence of
 * words both titles share in that order (not necessarily next to each other).
 *
 * DP table: c[i][j] = LCS length of the first i words of a and the first j words of b.
 *   c[i][j] = c[i-1][j-1] + 1                 if a[i-1] equals b[j-1]
 *   c[i][j] = max(c[i-1][j], c[i][j-1])       otherwise
 * Time and space: O(n * m) for n and m words.
 */
public final class LcsMatcher {

    private LcsMatcher() {}

    /** The common words (in order) and a similarity score between 0 and 1. */
    public record Result(List<String> commonWords, double score) {}

    public static int[][] table(List<String> a, List<String> b) {
        int n = a.size();
        int m = b.size();
        int[][] c = new int[n + 1][m + 1];
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                if (a.get(i - 1).equals(b.get(j - 1))) {
                    c[i][j] = c[i - 1][j - 1] + 1;
                } else {
                    c[i][j] = Math.max(c[i - 1][j], c[i][j - 1]);
                }
            }
        }
        return c;
    }

    /** Walks back through the table from c[n][m] to rebuild one longest common subsequence. */
    public static List<String> lcs(List<String> a, List<String> b) {
        int[][] c = table(a, b);
        List<String> result = new ArrayList<>();
        int i = a.size();
        int j = b.size();
        while (i > 0 && j > 0) {
            if (a.get(i - 1).equals(b.get(j - 1))) {
                result.add(a.get(i - 1));
                i--;
                j--;
            } else if (c[i - 1][j] >= c[i][j - 1]) {
                i--;
            } else {
                j--;
            }
        }
        Collections.reverse(result);
        return result;
    }

    /**
     * Similarity = 2 * |LCS| / (|a| + |b|). 1.0 means the same words in the same order;
     * dividing by both lengths stops a short title from matching every long title that contains it.
     */
    public static Result compare(List<String> a, List<String> b) {
        if (a.isEmpty() || b.isEmpty()) return new Result(List.of(), 0.0);
        List<String> common = lcs(a, b);
        double score = 2.0 * common.size() / (a.size() + b.size());
        return new Result(common, score);
    }
}
