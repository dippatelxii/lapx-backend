package com.lapx.engine.matching;

import java.util.ArrayList;
import java.util.List;

/**
 * FEATURE: Phrase search with the Knuth-Morris-Pratt (KMP) algorithm (Chapter 7, pattern matching).
 *
 * KMP first builds a failure function for the pattern: failure[j] = length of the longest proper
 * prefix of pattern[0..j] that is also a suffix of it. When a mismatch happens after j matched
 * characters, the pattern jumps to failure[j - 1] instead of starting again, so the text index
 * never moves backwards. Running time: O(m) to build the table + O(n) to scan = O(n + m).
 */
public final class KmpMatcher {

    private KmpMatcher() {}

    /** Positions found and the number of character comparisons done (shown in the demo). */
    public record Result(List<Integer> positions, long comparisons) {}

    /** failure[j] = length of the longest proper prefix of pattern[0..j] that is also its suffix. */
    public static int[] failureFunction(String pattern) {
        int m = pattern.length();
        int[] failure = new int[m];
        int j = 1;
        int k = 0;
        while (j < m) {
            if (pattern.charAt(j) == pattern.charAt(k)) {
                failure[j] = k + 1;   // k + 1 characters already match
                j++;
                k++;
            } else if (k > 0) {
                k = failure[k - 1];   // fall back to the next shorter border
            } else {
                failure[j] = 0;
                j++;
            }
        }
        return failure;
    }

    /** Every start index of {@code pattern} in {@code text}, overlapping matches included. */
    public static Result findAll(String text, String pattern) {
        List<Integer> positions = new ArrayList<>();
        int n = text.length();
        int m = pattern.length();
        if (m == 0 || m > n) return new Result(positions, 0);

        int[] failure = failureFunction(pattern);
        long comparisons = 0;
        int i = 0;   // index in text, never moves back
        int j = 0;   // index in pattern
        while (i < n) {
            comparisons++;
            if (text.charAt(i) == pattern.charAt(j)) {
                if (j == m - 1) {
                    positions.add(i - m + 1);   // full match
                    j = failure[j];             // keep going to find overlapping matches
                    i++;
                } else {
                    i++;
                    j++;
                }
            } else if (j > 0) {
                j = failure[j - 1];             // shift the pattern, text index stays
            } else {
                i++;
            }
        }
        return new Result(positions, comparisons);
    }
}
