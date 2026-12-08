package com.lapx.controller;

import com.lapx.dto.request.LaptopFilterRequest;
import com.lapx.dto.response.LaptopDetailDto;
import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.PageResponse;
import com.lapx.dto.response.RankedLaptopDto;
import com.lapx.dto.response.SimilarLaptopDto;
import com.lapx.security.CurrentUser;
import com.lapx.service.LaptopService;
import com.lapx.service.RecentlyViewedService;
import com.lapx.service.SimilarityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/laptops")
@RequiredArgsConstructor
public class LaptopController {

    private final LaptopService laptopService;
    private final SimilarityService similarityService;
    private final RecentlyViewedService recentlyViewedService;
    private final CurrentUser currentUser;

    /** Browse with multi-criteria filters, sort and pagination. */
    @GetMapping
    public PageResponse<RankedLaptopDto> list(LaptopFilterRequest filter) {
        return laptopService.list(filter);
    }

    /** Detail + prices on every retailer. Records "recently viewed" when logged in. */
    @GetMapping("/{id}")
    public LaptopDetailDto get(@PathVariable Long id) {
        LaptopDetailDto detail = laptopService.getDetail(id);
        currentUser.get().ifPresent(u -> recentlyViewedService.recordView(u, laptopService.getEntity(id)));
        return detail;
    }

    @GetMapping("/{id}/similar")
    public List<SimilarLaptopDto> similar(@PathVariable Long id, @RequestParam(defaultValue = "5") int limit) {
        return similarityService.findSimilar(id, limit);
    }
}
