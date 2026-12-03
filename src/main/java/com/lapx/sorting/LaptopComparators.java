package com.lapx.sorting;

import com.lapx.entity.Laptop;

import java.math.BigDecimal;
import java.util.Comparator;

public final class LaptopComparators {

    private LaptopComparators() {}

    public static final Comparator<Laptop> PRICE_ASC =
            Comparator.comparing(Laptop::getPriceCad, Comparator.nullsLast(BigDecimal::compareTo));

    public static final Comparator<Laptop> PRICE_DESC =
            Comparator.comparing(Laptop::getPriceCad, Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder()));

    public static Comparator<Laptop> of(SortOption option) {
        return switch (option == null ? SortOption.RELEVANCE : option) {
            case PRICE_ASC -> PRICE_ASC;
            case PRICE_DESC -> PRICE_DESC;
            case RELEVANCE -> (a, b) -> 0;
        };
    }
}
