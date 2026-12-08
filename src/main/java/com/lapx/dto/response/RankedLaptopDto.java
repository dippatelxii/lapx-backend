package com.lapx.dto.response;

/**
 * A laptop with its page-rank relevance for the current keywords.
 * @param score        total occurrences of the query words in the laptop's text (inverted index term counts)
 * @param matchedTerms how many distinct query words the laptop contains
 * @param queryTerms   how many distinct words the query has (0 = no keywords, nothing was ranked)
 */
public record RankedLaptopDto(LaptopDto laptop, int score, int matchedTerms, int queryTerms) {

    /** Browse without keywords: no relevance to show. */
    public static RankedLaptopDto unranked(LaptopDto laptop) {
        return new RankedLaptopDto(laptop, 0, 0, 0);
    }
}
