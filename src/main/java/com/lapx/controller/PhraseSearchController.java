package com.lapx.controller;

import com.lapx.dto.response.PhraseSearchResponse;
import com.lapx.service.PhraseSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Feature: exact phrase search with KMP. Public, like the other GET /api/search endpoints. */
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class PhraseSearchController {

    private final PhraseSearchService phraseSearchService;

    /** Example: GET /api/search/phrase?text=16gb ddr5&limit=10 */
    @GetMapping("/phrase")
    public PhraseSearchResponse phrase(@RequestParam String text,
                                       @RequestParam(defaultValue = "20") int limit) {
        return phraseSearchService.search(text, limit);
    }
}
