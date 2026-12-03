package com.lapx.engine.frequency;

import com.lapx.engine.Tokenizer;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * MANDATORY FEATURE: Frequency count.
 * Number of occurrences of a word in a piece of text (a crawled page's text, or a laptop's search_text).
 * Matching is case-insensitive on whole tokens, so "i7" does not match inside "i7-13700h".
 * A multi-word input ("gaming laptop") counts occurrences of that exact phrase.
 */
public final class FrequencyCounter {

    private FrequencyCounter() {}

    public static int count(String word, String text) {
        List<String> needle = Tokenizer.tokenize(word);
        if (needle.isEmpty()) return 0;
        List<String> tokens = Tokenizer.tokenize(text);
        int count = 0;
        outer:
        for (int i = 0; i + needle.size() <= tokens.size(); i++) {
            for (int j = 0; j < needle.size(); j++) {
                if (!tokens.get(i + j).equals(needle.get(j))) continue outer;
            }
            count++;
        }
        return count;
    }

    /** Word -> count for every token in {@code text}. */
    public static Map<String, Integer> countAll(String text) {
        Map<String, Integer> counts = new HashMap<>();
        for (String t : Tokenizer.tokenize(text)) counts.merge(t.toLowerCase(Locale.ROOT), 1, Integer::sum);
        return counts;
    }
}
