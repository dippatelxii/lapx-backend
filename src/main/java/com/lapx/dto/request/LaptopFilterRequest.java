package com.lapx.dto.request;

import com.lapx.sorting.SortOption;

import java.math.BigDecimal;
import java.util.List;

/**
 * Multi-criteria filter + sort + pagination, bound from query params, e.g.
 * /api/laptops?minPrice=500&maxPrice=1000&minRam=16&minStorage=512&storageType=SSD
 *            &cpu=Core i7&cpu=Ryzen 7&minScreen=15&brand=Lenovo&brand=Dell&sort=PRICE_ASC&page=0&size=10
 * All fields are optional.
 */
public record LaptopFilterRequest(
        String q,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Integer minRam,
        Integer minStorage,
        String storageType,
        List<String> cpu,          // cpu_family values, e.g. "Core i7", "Ryzen 7"
        BigDecimal minScreen,
        List<String> brand,
        List<String> site,         // source_site
        String condition,
        SortOption sort,
        Integer page,
        Integer size) {}
