package com.lapx.dto.response;

import java.time.LocalDateTime;

/** Feature: Search frequency - how many times a term has been searched. */
public record SearchFrequencyDto(String term, long count, LocalDateTime lastSearched) {}
