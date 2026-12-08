package com.lapx.controller;

import com.lapx.dto.response.TitleMatchResponse;
import com.lapx.service.TitleMatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Feature: same laptop on other retailers, found by LCS title matching. Public GET. */
@RestController
@RequestMapping("/api/laptops")
@RequiredArgsConstructor
public class TitleMatchController {

    private final TitleMatchService titleMatchService;

    /** Example: GET /api/laptops/3514/matches?minScore=0.6&limit=5 */
    @GetMapping("/{id}/matches")
    public TitleMatchResponse matches(@PathVariable Long id,
                                      @RequestParam(defaultValue = "0.6") double minScore,
                                      @RequestParam(defaultValue = "5") int limit) {
        return titleMatchService.findMatches(id, minScore, limit);
    }
}
