package com.lapx.engine.matching;

import java.util.ArrayList;
import java.util.List;

/**
 * Brute-force pattern matching, used only in tests as a reference to check that KMP finds
 * exactly the same matches. Worst case O(n * m): after a mismatch it restarts one position later.
 */
final class BruteForceMatcher {

    private BruteForceMatcher() {}

    static KmpMatcher.Result findAll(String text, String pattern) {
        List<Integer> positions = new ArrayList<>();
        int n = text.length();
        int m = pattern.length();
        long comparisons = 0;
        if (m == 0 || m > n) return new KmpMatcher.Result(positions, 0);

        for (int i = 0; i <= n - m; i++) {
            int j = 0;
            while (j < m) {
                comparisons++;
                if (text.charAt(i + j) != pattern.charAt(j)) break;
                j++;
            }
            if (j == m) positions.add(i);
        }
        return new KmpMatcher.Result(positions, comparisons);
    }
}
