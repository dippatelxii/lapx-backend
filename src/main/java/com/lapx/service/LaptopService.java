package com.lapx.service;

import com.lapx.dto.request.LaptopFilterRequest;
import com.lapx.dto.response.LaptopDetailDto;
import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.OfferDto;
import com.lapx.dto.response.PageResponse;
import com.lapx.dto.response.RankedLaptopDto;
import com.lapx.engine.SearchEngine;
import com.lapx.engine.Tokenizer;
import com.lapx.engine.ranking.RankedDocument;
import com.lapx.sorting.SortOption;
import org.springframework.data.jpa.domain.Specification;
import com.lapx.entity.Laptop;
import com.lapx.exception.ResourceNotFoundException;
import com.lapx.filter.LaptopSpecifications;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Browsing: filter + sort + paginate (in the database, offset/limit), detail page with every retailer's offer. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LaptopService {

    private final LaptopRepository laptopRepository;
    private final PaginationHelper paginationHelper;
    private final SearchEngine searchEngine;

    /**
     * Browse. Without keywords: filter + sort + paginate in the database.
     * With keywords ({@code q}): the inverted index finds the laptops containing the words and the page ranker
     * scores them; the filters are applied in SQL to just those laptops, and results are ordered by relevance
     * (or by price, ties keeping relevance order). Each result carries its relevance score.
     */
    public PageResponse<RankedLaptopDto> list(LaptopFilterRequest filter) {
        if (filter.q() == null || filter.q().isBlank()) {
            var pageable = paginationHelper.pageable(filter.page(), filter.size(),
                    filter.sort() == SortOption.RELEVANCE ? SortOption.PRICE_ASC : filter.sort());   // nothing to rank
            return PageResponse.from(laptopRepository.findAll(LaptopSpecifications.fromFilter(filter), pageable),
                    l -> RankedLaptopDto.unranked(LaptopDto.from(l)));
        }

        List<RankedDocument> ranked = searchEngine.search(filter.q());
        int queryTerms = new LinkedHashSet<>(Tokenizer.tokenize(filter.q())).size();
        int page = paginationHelper.page(filter.page()), size = paginationHelper.size(filter.size());
        if (ranked.isEmpty()) return PageResponse.ofList(List.of(), page, size);

        Map<Long, Integer> position = new HashMap<>();
        Map<Long, RankedDocument> byId = new HashMap<>();
        for (int i = 0; i < ranked.size(); i++) {
            position.put(ranked.get(i).docId(), i);
            byId.put(ranked.get(i).docId(), ranked.get(i));
        }
        Specification<Laptop> spec = LaptopSpecifications.fromFilter(filter)
                .and((root, query, cb) -> root.get("id").in(byId.keySet()));

        Comparator<Laptop> byRank = Comparator.comparing(l -> position.get(l.getId()));
        Comparator<Laptop> order = switch (filter.sort() == null ? SortOption.RELEVANCE : filter.sort()) {
            case PRICE_ASC -> Comparator.comparing(Laptop::getPriceCad, Comparator.nullsLast(Comparator.<BigDecimal>naturalOrder())).thenComparing(byRank);
            case PRICE_DESC -> Comparator.comparing(Laptop::getPriceCad, Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder())).thenComparing(byRank);
            case RELEVANCE -> byRank;
        };
        List<RankedLaptopDto> all = laptopRepository.findAll(spec).stream()
                .sorted(order)
                .map(l -> {
                    RankedDocument d = byId.get(l.getId());
                    return new RankedLaptopDto(LaptopDto.from(l), d.score(), d.matchedTerms(), queryTerms);
                })
                .toList();
        return PageResponse.ofList(all, page, size);
    }

    public Laptop getEntity(Long id) {
        return laptopRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Laptop " + id + " not found"));
    }

    public List<Laptop> getEntities(List<Long> ids) {
        return ids.stream().map(this::getEntity).toList();
    }

    public LaptopDetailDto getDetail(Long id) {
        Laptop laptop = getEntity(id);
        return new LaptopDetailDto(LaptopDto.from(laptop), getOffers(laptop));
    }

    /** Same laptop on every retailer (same group_id), cheapest first; every offer at the minimum price is flagged. */
    public List<OfferDto> getOffers(Laptop laptop) {
        if (laptop.getGroupId() == null) return List.of(OfferDto.from(laptop, true));
        List<Laptop> group = laptopRepository.findByGroupIdOrderByPriceCadAsc(laptop.getGroupId());
        BigDecimal min = group.stream().map(Laptop::getPriceCad).filter(Objects::nonNull)
                .min(BigDecimal::compareTo).orElse(null);
        return group.stream()
                .map(l -> OfferDto.from(l, min != null && l.getPriceCad() != null && l.getPriceCad().compareTo(min) == 0))
                .toList();
    }

    /** Lowest price for this laptop across all retailers. */
    public BigDecimal lowestPrice(Laptop laptop) {
        return getOffers(laptop).stream().filter(OfferDto::lowest).map(OfferDto::priceCad).findFirst()
                .orElse(laptop.getPriceCad());
    }
}
