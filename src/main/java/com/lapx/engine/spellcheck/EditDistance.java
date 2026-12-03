package com.lapx.engine.spellcheck;

/**
 * Levenshtein edit distance (insert / delete / substitute = cost 1) using dynamic programming.
 * dp[i][j] = distance between the first i chars of a and the first j chars of b.
 * Only two rows are kept, so memory is O(min(|a|,|b|)).
 */
public final class EditDistance {

    private EditDistance() {}

    public static int compute(String a, String b) {
        if (a == null) a = "";
        if (b == null) b = "";
        if (a.length() < b.length()) { String t = a; a = b; b = t; }   // b is the shorter one

        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;

        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1,   // insert
                                            prev[j] + 1),      // delete
                                   prev[j - 1] + cost);        // substitute
            }
            int[] t = prev; prev = curr; curr = t;
        }
        return prev[b.length()];
    }
}
