package com.lapx.similarity;

/**
 * Numeric representation of a laptop, each dimension min-max normalised to [0,1] and then weighted:
 * [price, log2(ram), log2(storage), screen, cpuTier, ssd, dedicatedGpu, touchscreen]
 */
public record FeatureVector(long laptopId, double[] values) {}
