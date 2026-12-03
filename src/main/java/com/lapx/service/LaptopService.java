package com.lapx.service;

import com.lapx.dto.request.LaptopFilterRequest;
import com.lapx.dto.response.LaptopDetailDto;
import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.OfferDto;
import com.lapx.dto.response.PageResponse;
import com.lapx.entity.Laptop;
import com.lapx.exception.ResourceNotFoundException;
import com.lapx.filter.LaptopSpecifications;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Browsing: filter + sort + paginate (in the database, offset/limit), detail page with every retailer's offer. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LaptopService {

    private final LaptopRepository laptopRepository;
    private final PaginationHelper paginationHelper;

    public PageResponse<LaptopDto> list(LaptopFilterRequest filter) {
        var pageable = paginationHelper.pageable(filter.page(), filter.size(), filter.sort());
        return PageResponse.from(laptopRepository.findAll(LaptopSpecifications.fromFilter(filter), pageable), LaptopDto::from);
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
