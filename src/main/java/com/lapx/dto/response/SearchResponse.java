package com.lapx.dto.response;

import java.util.List;

/**
 * @param results       ranked laptops for this page
 * @param suggestions   spell-checked alternative queries ("Did you mean ...?"); filled when the query
 *                      has words that are not in the vocabulary
 * @param unknownWords  the query words that were not found in the vocabulary
 */
public record SearchResponse(String query, PageResponse<RankedLaptopDto> results,
                             List<String> suggestions, List<String> unknownWords) {}
