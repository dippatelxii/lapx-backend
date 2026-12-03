package com.lapx.engine.index;

import com.lapx.engine.Tokenizer;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * MANDATORY FEATURE: Inverted indexing.
 *
 * Maps each word -> (documentId -> occurrences of that word in the document).
 * Example: "rtx" -> {12: 2, 57: 1}
 * A query only touches the posting lists of its own words instead of scanning every laptop.
 */
public class InvertedIndex {

    /** term -> (docId -> term frequency in that doc) */
    private final Map<String, Map<Long, Integer>> postings = new HashMap<>();
    /** term -> total occurrences across all docs (used to rank completions / suggestions) */
    private final Map<String, Integer> collectionFrequency = new HashMap<>();
    private int documentCount;

    /** Tokenize {@code text} and record each token's count for {@code docId}. */
    public void addDocument(long docId, String text) {
        documentCount++;
        for (String token : Tokenizer.tokenize(text)) {
            postings.computeIfAbsent(token, k -> new HashMap<>()).merge(docId, 1, Integer::sum);
            collectionFrequency.merge(token, 1, Integer::sum);
        }
    }

    /** @return docId -> occurrence count for the given term (empty map if none). */
    public Map<Long, Integer> getPostings(String term) {
        if (term == null) return Map.of();
        Map<Long, Integer> p = postings.get(term.toLowerCase(Locale.ROOT));
        return p == null ? Map.of() : Collections.unmodifiableMap(p);
    }

    /** Number of documents that contain {@code term}. */
    public int documentFrequency(String term) {
        return getPostings(term).size();
    }

    public boolean contains(String term) {
        return term != null && postings.containsKey(term.toLowerCase(Locale.ROOT));
    }

    /** @return every distinct term in the index (used to build the spell-check vocabulary and trie). */
    public Set<String> vocabulary() {
        return Collections.unmodifiableSet(postings.keySet());
    }

    /** term -> total occurrences across all documents. */
    public Map<String, Integer> termFrequencies() {
        return Collections.unmodifiableMap(collectionFrequency);
    }

    public int documentCount() {
        return documentCount;
    }

    public void clear() {
        postings.clear();
        collectionFrequency.clear();
        documentCount = 0;
    }
}
