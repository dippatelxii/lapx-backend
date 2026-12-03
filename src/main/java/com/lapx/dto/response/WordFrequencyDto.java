package com.lapx.dto.response;

/**
 * Feature: Frequency count - occurrences of a word in a specific URL.
 * @param source     "live page" when the URL was fetched, "stored listing" when the page could not be
 *                   fetched (e.g. bot protection) and the scraped text of that URL was used instead
 * @param totalWords number of words on the page, for context
 */
public record WordFrequencyDto(String word, String url, int count, String source, int totalWords) {}
