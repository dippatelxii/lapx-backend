package com.lapx.engine.matching;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KmpMatcherTest {

    @Test
    void failureFunctionMatchesTextbookExample() {
        assertArrayEquals(new int[]{0, 0, 1, 0, 1, 2}, KmpMatcher.failureFunction("abacab"));
        assertArrayEquals(new int[]{0, 1, 2, 3}, KmpMatcher.failureFunction("aaaa"));
    }

    @Test
    void findsAllMatchesIncludingOverlapping() {
        assertEquals(List.of(0, 1, 2, 3, 4), KmpMatcher.findAll("aaaaaa", "aa").positions());
        assertEquals(List.of(5), KmpMatcher.findAll("asus 16gb ddr5 laptop", "16gb ddr5").positions());
        assertEquals(List.of(), KmpMatcher.findAll("asus laptop", "ddr5").positions());
        assertEquals(List.of(), KmpMatcher.findAll("ab", "abc").positions());
    }

    @Test
    void agreesWithBruteForceAndStaysLinear() {
        Random r = new Random(7);
        for (int t = 0; t < 500; t++) {
            String text = randomString(r, 200);
            String pattern = randomString(r, 1 + r.nextInt(5));
            KmpMatcher.Result kmp = KmpMatcher.findAll(text, pattern);
            KmpMatcher.Result brute = BruteForceMatcher.findAll(text, pattern);
            assertEquals(brute.positions(), kmp.positions());
            assertTrue(kmp.comparisons() <= 2L * text.length());   // O(n) bound for the scan
        }
    }

    private static String randomString(Random r, int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) sb.append((char) ('a' + r.nextInt(2)));
        return sb.toString();
    }
}
