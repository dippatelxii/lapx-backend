package com.lapx.dto.response;

import java.time.LocalDateTime;

public record SearchHistoryDto(Long id, String query, LocalDateTime searchedAt) {}
