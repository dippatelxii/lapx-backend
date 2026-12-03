package com.lapx.service;

import com.lapx.config.LapxProperties;
import com.lapx.sorting.SortOption;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** OPTIONAL FEATURE: Search result pagination - clamps page/size and maps them to offset/limit. */
@Component
@RequiredArgsConstructor
public class PaginationHelper {

    private final LapxProperties properties;

    public int page(Integer page) {
        return page == null || page < 0 ? 0 : page;
    }

    public int size(Integer size) {
        if (size == null || size <= 0) return properties.pagination().defaultSize();
        return Math.min(size, properties.pagination().maxSize());
    }

    public Pageable pageable(Integer page, Integer size, SortOption sort) {
        Sort s = switch (sort == null ? SortOption.RELEVANCE : sort) {
            case PRICE_ASC -> Sort.by(Sort.Direction.ASC, "priceCad");
            case PRICE_DESC -> Sort.by(Sort.Direction.DESC, "priceCad");
            case RELEVANCE -> Sort.by("id");
        };
        return PageRequest.of(page(page), size(size), s);
    }
}
