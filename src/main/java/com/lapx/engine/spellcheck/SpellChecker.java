package com.lapx.engine.spellcheck;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * MANDATORY FEATURE: Spell checking.
 *
 * Vocabulary = every word that exists in the scraped/crawled text, with its frequency.
 * For an unknown word, every vocabulary word within {@code maxDistance} edits ({@link EditDistance})
 * is a candidate; candidates are ranked by distance, then by how common the word is.
 */
public class SpellChecker {

    private final Map<String, Integer> vocabulary = new HashMap<>();

    public void buildVocabulary(Map<String, Integer> wordFrequencies) {
        vocabulary.clear();
        wordFrequencies.forEach((w, f) -> {
            if (w != null && !w.isBlank()) vocabulary.merge(w.toLowerCase(Locale.ROOT), f, Integer::sum);
        });
    }

    public boolean isKnown(String word) {
        return word != null && vocabulary.containsKey(word.toLowerCase(Locale.ROOT));
    }

    public int vocabularySize() {
        return vocabulary.size();
    }

    /** @return up to {@code limit} vocabulary words with 0 &lt; edit distance &lt;= {@code maxDistance}, best first. */
    public List<String> suggest(String word, int maxDistance, int limit) {
        if (word == null || word.isBlank()) return List.of();
        String w = word.toLowerCase(Locale.ROOT).trim();
        // short words: allow only 1 edit, otherwise "hp" -> "i5", "lg", ...
        int max = w.length() <= 3 ? Math.min(1, maxDistance) : maxDistance;

        List<Candidate> candidates = new ArrayList<>();
        for (Map.Entry<String, Integer> e : vocabulary.entrySet()) {
            String v = e.getKey();
            if (Math.abs(v.length() - w.length()) > max) continue;   // cheap pruning before DP
            if (v.equals(w)) continue;
            int d = EditDistance.compute(w, v);
            if (d <= max) candidates.add(new Candidate(v, d, e.getValue()));
        }
        candidates.sort(Comparator.comparingInt(Candidate::distance)
                .thenComparing(Comparator.comparingInt(Candidate::frequency).reversed())
                .thenComparing(Candidate::word));
        return candidates.stream().limit(limit).map(Candidate::word).toList();
    }

    private record Candidate(String word, int distance, int frequency) {}
}
