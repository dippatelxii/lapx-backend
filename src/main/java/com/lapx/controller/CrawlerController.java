package com.lapx.controller;

import com.lapx.dto.response.CrawlResultDto;
import com.lapx.service.CrawlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin endpoints to trigger a crawl (requires JWT). The request returns when the crawl is done. */
@RestController
@RequestMapping("/api/admin/crawl")
@RequiredArgsConstructor
public class CrawlerController {

    private final CrawlerService crawlerService;

    @GetMapping("/sites")
    public List<String> sites() {
        return crawlerService.availableSites();
    }

    /** POST /api/admin/crawl?site=Canada Computers&maxPages=20  (omit site to crawl all four) */
    @PostMapping
    public List<CrawlResultDto> crawl(@RequestParam(required = false) String site,
                                      @RequestParam(required = false) Integer maxPages) {
        return crawlerService.crawl(site, maxPages);
    }
}
