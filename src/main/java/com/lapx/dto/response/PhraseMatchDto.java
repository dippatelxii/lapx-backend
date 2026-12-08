package com.lapx.dto.response;

import java.util.List;

/** Feature: KMP phrase search - one laptop whose title contains the phrase, and where it occurs. */
public record PhraseMatchDto(LaptopDto laptop, List<Integer> positions) {}
