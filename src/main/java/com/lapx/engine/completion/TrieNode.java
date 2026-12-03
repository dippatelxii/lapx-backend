package com.lapx.engine.completion;

import java.util.HashMap;
import java.util.Map;

class TrieNode {
    final Map<Character, TrieNode> children = new HashMap<>();
    boolean endOfWord;
    int frequency;   // how often the word appears, used to rank completions
}
