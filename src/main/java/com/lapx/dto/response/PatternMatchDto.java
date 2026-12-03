package com.lapx.dto.response;

import java.util.List;

/** Feature: Finding patterns with regex - which pattern was applied and what it matched. */
public record PatternMatchDto(String patternName, String regex, List<String> matches) {}
