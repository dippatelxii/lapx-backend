package com.lapx.controller;

import com.lapx.dto.response.TopDealsResponse;
import com.lapx.service.TopDealsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/** Feature: Top-K best deals with a hand-written binary heap. Public GET under /api/laptops. */
@RestController
@RequestMapping("/api/laptops")
@RequiredArgsConstructor
public class TopDealsController {

    private final TopDealsService topDealsService;

    /** Example: GET /api/laptops/deals?by=value&k=10&minRam=16&maxPrice=1200&brand=Lenovo */
    @GetMapping("/deals")
    public TopDealsResponse deals(@RequestParam(defaultValue = "value") String by,
                                  @RequestParam(defaultValue = "10") int k,
                                  @RequestParam(required = false) Integer minRam,
                                  @RequestParam(required = false) BigDecimal maxPrice,
                                  @RequestParam(required = false) String brand) {
        return topDealsService.topDeals(by, k, minRam, maxPrice, brand);
    }
}
