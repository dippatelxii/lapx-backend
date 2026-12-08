package com.lapx.controller;

import com.lapx.dto.response.PatternMatchDto;
import com.lapx.dto.response.SearchFrequencyDto;
import com.lapx.dto.response.SearchResponse;
import com.lapx.dto.response.WordFrequencyDto;
import com.lapx.security.CurrentUser;
import com.lapx.service.SearchService;
import com.lapx.sorting.SortOption;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;
    private final CurrentUser currentUser;

    /** Keyword search: inverted index + page ranking + optional price sort + pagination + spell suggestions. */
    @GetMapping
    public SearchResponse search(@RequestParam String q,
                                 @RequestParam(required = false) Integer page,
                                 @RequestParam(required = false) Integer size,
                                 @RequestParam(required = false) SortOption sort,
                                 // false for re-fetches of the same search (paging, sorting) so they are not counted again
                                 @RequestParam(defaultValue = "true") boolean record,
                                 HttpServletRequest request) {
        // Identifies an anonymous browser so a duplicate request for the same search is counted once
        String client = request.getRemoteAddr() + "|" + request.getHeader("User-Agent");
        return searchService.search(q, page, size, sort, record, client, currentUser.get());
    }

    @GetMapping("/autocomplete")
    public List<String> autocomplete(@RequestParam String prefix, @RequestParam(defaultValue = "8") int limit) {
        return searchService.autocomplete(prefix, limit);
    }

    @GetMapping("/spellcheck")
    public List<String> spellcheck(@RequestParam String word, @RequestParam(defaultValue = "5") int limit) {
        return searchService.spellSuggestions(word, limit);
    }

    /** Frequency count: occurrences of a word on a retailer product page. */
    @GetMapping("/frequency")
    public WordFrequencyDto frequency(@RequestParam String word, @RequestParam String url) {
        return searchService.wordFrequency(word, url);
    }

    /** Search frequency: most searched words. */
    @GetMapping("/popular")
    public List<SearchFrequencyDto> popular(@RequestParam(defaultValue = "10") int limit) {
        return searchService.topSearches(limit);
    }

    /** Search frequency: how many times one word has been searched. */
    @GetMapping("/count")
    public SearchFrequencyDto count(@RequestParam String term) {
        return searchService.searchCount(term);
    }

    /** POST because the body can be a large block of text. Public: see SecurityConfig. */
    @PostMapping(value = "/patterns", consumes = {"text/plain", "application/json"})
    public List<PatternMatchDto> patterns(@RequestBody String text) {
        return searchService.findPatterns(text);
    }
}
