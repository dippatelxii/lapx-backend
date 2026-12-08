package com.lapx.dto.response;

import java.util.List;

/**
 * Feature: LCS matching - one listing on another retailer that looks like the same laptop.
 * sameGroup says whether the existing group_id (from the CSV) agrees with the LCS result.
 */
public record TitleMatchDto(LaptopDto laptop, double score, List<String> commonWords, boolean sameGroup) {}
