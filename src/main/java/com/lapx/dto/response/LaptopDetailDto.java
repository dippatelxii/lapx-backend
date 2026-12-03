package com.lapx.dto.response;

import java.util.List;

/** Laptop detail page: specs + offers from every retailer. */
public record LaptopDetailDto(LaptopDto laptop, List<OfferDto> offers) {}
