package com.lapx.regex;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

/**
 * MANDATORY FEATURE: Finding patterns using regular expressions.
 * Applies {@link SpecPattern}s to text to extract specs, prices, URLs, emails, phone numbers, etc.
 */
public final class PatternFinder {

    private PatternFinder() {}

    /** @return every distinct substring of {@code text} matched by {@code pattern}, in order of appearance. */
    public static List<String> findAll(SpecPattern pattern, String text) {
        if (text == null || text.isEmpty()) return List.of();
        LinkedHashSet<String> matches = new LinkedHashSet<>();
        Matcher m = pattern.pattern().matcher(text);
        while (m.find()) matches.add(m.group().trim());
        return new ArrayList<>(matches);
    }

    /** First match or {@code null}. */
    public static String findFirst(SpecPattern pattern, String text) {
        if (text == null) return null;
        Matcher m = pattern.pattern().matcher(text);
        return m.find() ? m.group().trim() : null;
    }

    /** Runs every SpecPattern over the text; only patterns with at least one match are returned. */
    public static Map<SpecPattern, List<String>> findAllPatterns(String text) {
        Map<SpecPattern, List<String>> result = new LinkedHashMap<>();
        for (SpecPattern p : SpecPattern.values()) {
            List<String> found = findAll(p, text);
            if (!found.isEmpty()) result.put(p, found);
        }
        return result;
    }
}
