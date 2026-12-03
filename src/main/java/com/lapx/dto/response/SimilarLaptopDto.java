package com.lapx.dto.response;

/** Feature: Product similarity - a laptop and its similarity score (0..1) to the selected one. */
public record SimilarLaptopDto(LaptopDto laptop, double score) {}
