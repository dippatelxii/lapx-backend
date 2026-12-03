package com.lapx.export;

import com.lapx.dto.response.ComparisonDto;

/** OPTIONAL FEATURE: Export comparison report. */
public interface ComparisonExporter {
    byte[] export(ComparisonDto comparison);
    String contentType();
    String fileExtension();
}
