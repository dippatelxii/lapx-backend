package com.lapx.controller;

import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.SearchHistoryDto;
import com.lapx.security.CurrentUser;
import com.lapx.service.RecentlyViewedService;
import com.lapx.service.SearchHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Per-user search history and recently viewed laptops. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HistoryController {

    private final SearchHistoryService searchHistoryService;
    private final RecentlyViewedService recentlyViewedService;
    private final CurrentUser currentUser;

    @GetMapping("/history")
    public List<SearchHistoryDto> history(@RequestParam(defaultValue = "20") int limit) {
        return searchHistoryService.history(currentUser.require(), limit);
    }

    @DeleteMapping("/history")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearHistory() {
        searchHistoryService.clear(currentUser.require());
    }

    @GetMapping("/recently-viewed")
    public List<LaptopDto> recentlyViewed(@RequestParam(defaultValue = "10") int limit) {
        return recentlyViewedService.list(currentUser.require(), limit);
    }
}
