package com.lapx.dto.response;

import com.lapx.entity.Laptop;

import java.math.BigDecimal;

/** The price of one laptop on one retailer. A list of these powers the "where to buy" table. */
public record OfferDto(Long laptopId, String sourceSite, BigDecimal priceCad, String condition,
                       String productUrl, boolean lowest) {

    public static OfferDto from(Laptop l, boolean lowest) {
        return new OfferDto(l.getId(), l.getSourceSite(), l.getPriceCad(), l.getCondition(),
                l.getProductUrl(), lowest);
    }
}
