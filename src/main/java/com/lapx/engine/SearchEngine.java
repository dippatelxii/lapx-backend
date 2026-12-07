package com.lapx.engine;

import com.lapx.engine.completion.Trie;
import com.lapx.engine.index.InvertedIndex;
import com.lapx.engine.ranking.PageRanker;
import com.lapx.engine.ranking.RankedDocument;
import com.lapx.engine.spellcheck.SpellChecker;
import com.lapx.entity.Laptop;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Facade over the in-memory search structures (inverted index, trie, spell checker, ranker).
 * Built from the laptops table at startup; call {@link #build} again after the laptops table changes. A rebuild creates new structures
 * and swaps them in one step, so searches running at the same time never see a half-built index.
 */
@Slf4j
@Component
public class SearchEngine {

    private final PageRanker ranker = new PageRanker();
    private volatile Snapshot snapshot = new Snapshot(new InvertedIndex(), new Trie(), new SpellChecker(), Map.of());

    private record Snapshot(InvertedIndex index, Trie trie, SpellChecker spellChecker, Map<Long, BigDecimal> prices) {}

    /** (Re)build index, trie and vocabulary from all laptops. */
    public synchronized void build(List<Laptop> laptops) {
        long start = System.currentTimeMillis();
        InvertedIndex index = new InvertedIndex();
        Map<Long, BigDecimal> prices = new HashMap<>();
        for (Laptop l : laptops) {
            // search_text already contains the title plus normalised specs ("16gb ram 512gb ssd")
            String text = l.getSearchText() != null ? l.getSearchText() : l.getTitle();
            index.addDocument(l.getId(), text);
            if (l.getPriceCad() != null) prices.put(l.getId(), l.getPriceCad());
        }
        Trie trie = new Trie();
        index.termFrequencies().forEach(trie::insert);
        SpellChecker spellChecker = new SpellChecker();
        spellChecker.buildVocabulary(index.termFrequencies());

        snapshot = new Snapshot(index, trie, spellChecker, prices);
        log.info("Search engine built: {} documents, {} distinct words in {} ms",
                index.documentCount(), index.vocabulary().size(), System.currentTimeMillis() - start);
    }

    /**
     * Tokenize the query, look up each term's postings, rank documents best first.
     * If some documents contain every query word, only those are returned (AND); otherwise the
     * partial matches are returned (OR), still ranked by how many words they contain.
     */
    public List<RankedDocument> search(String query) {
        Snapshot s = snapshot;
        List<Map<Long, Integer>> postings = new ArrayList<>();
        for (String term : new LinkedHashSet<>(Tokenizer.tokenize(query))) {
            postings.add(s.index().getPostings(term));
        }
        List<RankedDocument> ranked = ranker.rank(postings);
        int terms = postings.size();
        boolean anyFullMatch = !ranked.isEmpty() && ranked.get(0).matchedTerms() == terms;
        return anyFullMatch ? ranked.stream().filter(d -> d.matchedTerms() == terms).toList() : ranked;
    }

    public List<String> complete(String prefix, int limit) {
        return snapshot.trie().complete(prefix, limit);
    }

    public List<String> suggest(String word, int limit) {
        return snapshot.spellChecker().suggest(word, 2, limit);
    }

    public boolean isKnownWord(String word) {
        return snapshot.spellChecker().isKnown(word);
    }

    /** Price of a laptop from the index snapshot (lets search results be sorted without a DB round trip). */
    public BigDecimal price(long laptopId) {
        return snapshot.prices().get(laptopId);
    }

    public int documentCount() {
        return snapshot.index().documentCount();
    }
}
