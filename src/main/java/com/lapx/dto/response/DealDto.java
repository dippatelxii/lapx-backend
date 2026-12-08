package com.lapx.dto.response;

/**
 * Feature: Top-K best deals - a laptop, its value score (spec points per $1,000, adjusted for age)
 * and the estimated year its processor came out (null if unknown).
 */
public record DealDto(int rank, LaptopDto laptop, double valueScore, Integer processorYear) {}
