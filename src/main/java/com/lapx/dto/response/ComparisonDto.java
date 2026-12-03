package com.lapx.dto.response;

import java.util.List;
import java.util.Map;

/**
 * Side-by-side comparison.
 * @param rows spec name -> one value per laptop (same order as {@code laptops})
 */
public record ComparisonDto(List<LaptopDto> laptops, Map<String, List<String>> rows) {}
