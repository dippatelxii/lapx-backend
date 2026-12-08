package com.lapx.dto.response;

import java.util.List;

/**
 * Feature: KMP phrase search - results plus the numbers used in the demo:
 * KMP never compares more than 2n characters for n characters of text, so kmpComparisons
 * stays below 2 * charactersScanned (linear time, O(n + m)).
 */
public record PhraseSearchResponse(
        String phrase,
        int laptopsScanned,
        int laptopsMatched,
        int totalOccurrences,
        long kmpComparisons,
        long charactersScanned,
        long timeMs,
        List<PhraseMatchDto> results) {}
