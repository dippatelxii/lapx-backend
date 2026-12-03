package com.lapx.engine.ranking;

/**
 * @param score        total occurrences of all query keywords in the document
 * @param matchedTerms how many distinct query keywords the document contains
 */
public record RankedDocument(long docId, int score, int matchedTerms) {}
