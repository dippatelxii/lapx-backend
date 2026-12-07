package com.lapx.dto.response;

/** Feature: Top-K best deals - a laptop and its value score (spec points per $1,000). */
public record DealDto(int rank, LaptopDto laptop, double valueScore) {}
