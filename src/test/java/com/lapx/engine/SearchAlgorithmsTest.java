package com.lapx.engine;

import com.lapx.engine.completion.Trie;
import com.lapx.engine.frequency.FrequencyCounter;
import com.lapx.engine.index.InvertedIndex;
import com.lapx.engine.ranking.PageRanker;
import com.lapx.engine.ranking.RankedDocument;
import com.lapx.engine.spellcheck.EditDistance;
import com.lapx.engine.spellcheck.SpellChecker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SearchAlgorithmsTest {

    @Test
    void editDistance() {
        assertEquals(3, EditDistance.compute("kitten", "sitting"));
        assertEquals(0, EditDistance.compute("dell", "dell"));
        assertEquals(1, EditDistance.compute("lenvo", "lenovo"));
        assertEquals(4, EditDistance.compute("", "asus"));
    }

    @Test
    void invertedIndexCountsOccurrencesPerDocument() {
        InvertedIndex idx = new InvertedIndex();
        idx.addDocument(1, "Dell XPS gaming dell");
        idx.addDocument(2, "HP Omen gaming");
        assertEquals(Map.of(1L, 2), idx.getPostings("dell"));
        assertEquals(2, idx.documentFrequency("gaming"));
        assertTrue(idx.getPostings("lenovo").isEmpty());
        assertEquals(3, idx.termFrequencies().get("dell") + idx.termFrequencies().get("hp"));
    }

    @Test
    void pageRankerPrefersMoreMatchedTermsThenMoreOccurrences() {
        // doc 1: "gaming" x5 only; doc 2: "gaming" x1 + "rtx" x1; doc 3: "gaming" x2
        List<Map<Long, Integer>> postings = List.of(Map.of(1L, 5, 2L, 1, 3L, 2), Map.of(2L, 1));
        List<RankedDocument> ranked = new PageRanker().rank(postings);
        assertEquals(List.of(2L, 1L, 3L), ranked.stream().map(RankedDocument::docId).toList());
        assertEquals(List.of(2L, 1L), new PageRanker().topK(postings, 2).stream().map(RankedDocument::docId).toList());
    }

    @Test
    void trieCompletesByFrequency() {
        Trie trie = new Trie();
        trie.insert("thinkpad", 50);
        trie.insert("thinkbook", 10);
        trie.insert("think", 1);
        trie.insert("lenovo", 99);
        assertEquals(List.of("thinkpad", "thinkbook"), trie.complete("thin", 2));
        assertEquals(List.of("thinkpad", "thinkbook", "think"), trie.complete("THINK", 10));
        assertTrue(trie.complete("xyz", 5).isEmpty());
    }

    @Test
    void spellCheckerSuggestsClosestCommonWord() {
        SpellChecker sc = new SpellChecker();
        sc.buildVocabulary(Map.of("lenovo", 100, "legion", 30, "thinkpad", 40, "dell", 50));
        assertEquals("lenovo", sc.suggest("lenvo", 2, 3).get(0));
        assertEquals("thinkpad", sc.suggest("thinkpd", 2, 3).get(0));
        assertTrue(sc.isKnown("Dell"));
        assertFalse(sc.isKnown("del"));
    }

    @Test
    void frequencyCounterMatchesWholeTokensAndPhrases() {
        String text = "Gaming laptop. The best gaming laptop for gaming! i7 i7-13700h";
        assertEquals(3, FrequencyCounter.count("gaming", text));
        assertEquals(2, FrequencyCounter.count("gaming laptop", text));
        assertEquals(1, FrequencyCounter.count("i7", text));
    }
}
