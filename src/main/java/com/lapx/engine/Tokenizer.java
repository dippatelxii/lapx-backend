package com.lapx.engine;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Shared text normalisation used by the index, trie, spell checker and frequency counter. */
public final class Tokenizer {

    private Tokenizer() {}

    /** Lower-cases and splits on anything that is not a letter, digit, '.' or '-' (keeps "i7-13700h", "15.6"). */
    public static List<String> tokenize(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9.\\-]+"))
                .map(t -> t.replaceAll("^[.\\-]+|[.\\-]+$", ""))
                .filter(t -> !t.isEmpty())
                .toList();
    }
}
