package com.lapx.dto.response;

/** A search hit with its page-rank score (keyword occurrences). */
public record RankedLaptopDto(LaptopDto laptop, int score) {}
