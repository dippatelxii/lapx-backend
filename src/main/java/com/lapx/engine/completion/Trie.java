package com.lapx.engine.completion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * MANDATORY FEATURE: Word completion.
 *
 * Prefix tree built from the vocabulary. {@link #complete(String, int)} walks down to the node for
 * the prefix, collects every word below it with DFS, and keeps the {@code limit} most frequent with
 * a min-heap of size {@code limit}.
 */
public class Trie {

    private final TrieNode root = new TrieNode();
    private int size;

    public void insert(String word, int frequency) {
        if (word == null || word.isBlank()) return;
        TrieNode node = root;
        for (char c : word.toLowerCase(Locale.ROOT).toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
        }
        if (!node.endOfWord) size++;
        node.endOfWord = true;
        node.frequency += Math.max(frequency, 1);
    }

    public boolean contains(String word) {
        TrieNode n = find(word);
        return n != null && n.endOfWord;
    }

    /** @return up to {@code limit} words starting with {@code prefix}, most frequent first. */
    public List<String> complete(String prefix, int limit) {
        if (prefix == null || prefix.isBlank() || limit <= 0) return List.of();
        String p = prefix.toLowerCase(Locale.ROOT).trim();
        TrieNode start = find(p);
        if (start == null) return List.of();

        // min-heap on frequency (ties: alphabetically later word is "smaller") -> keeps the top `limit`
        Comparator<WordFreq> order = Comparator.comparingInt(WordFreq::frequency)
                .thenComparing(WordFreq::word, Comparator.reverseOrder());
        PriorityQueue<WordFreq> heap = new PriorityQueue<>(order);
        collect(start, new StringBuilder(p), heap, limit, order);

        List<String> result = new ArrayList<>(heap.size());
        while (!heap.isEmpty()) result.add(heap.poll().word());
        java.util.Collections.reverse(result);
        return result;
    }

    public int size() {
        return size;
    }

    private TrieNode find(String word) {
        if (word == null) return null;
        TrieNode node = root;
        for (char c : word.toLowerCase(Locale.ROOT).toCharArray()) {
            node = node.children.get(c);
            if (node == null) return null;
        }
        return node;
    }

    private void collect(TrieNode node, StringBuilder sb, PriorityQueue<WordFreq> heap, int limit,
                         Comparator<WordFreq> order) {
        if (node.endOfWord) {
            WordFreq wf = new WordFreq(sb.toString(), node.frequency);
            if (heap.size() < limit) {
                heap.add(wf);
            } else if (order.compare(wf, heap.peek()) > 0) {
                heap.poll();
                heap.add(wf);
            }
        }
        for (Map.Entry<Character, TrieNode> e : node.children.entrySet()) {
            sb.append(e.getKey());
            collect(e.getValue(), sb, heap, limit, order);
            sb.deleteCharAt(sb.length() - 1);
        }
    }

    private record WordFreq(String word, int frequency) {}
}
