package com.lapx.dto.response;

import java.util.List;

/**
 * Feature: Top-K best deals - the deals plus the numbers used in the demo:
 * comparisons made by the size-k heap versus about n * log2(n) for sorting every laptop.
 * skippedImplausibleSpecs = records left out because their RAM or storage cannot be real.
 */
public record TopDealsResponse(
        String by,
        int k,
        int laptopsScanned,
        int skippedImplausibleSpecs,
        long heapComparisons,
        long fullSortComparisonsEstimate,
        long timeMs,
        List<DealDto> deals) {}
