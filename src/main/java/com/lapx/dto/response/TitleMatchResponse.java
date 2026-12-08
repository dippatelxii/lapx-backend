package com.lapx.dto.response;

import java.util.List;

/** Feature: LCS matching - the laptop we started from, how many titles were compared, and the matches. */
public record TitleMatchResponse(
        LaptopDto laptop,
        int candidatesCompared,
        double minScore,
        long timeMs,
        List<TitleMatchDto> matches) {}
