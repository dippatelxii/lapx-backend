package com.lapx.controller;

import com.lapx.dto.response.ComparisonDto;
import com.lapx.export.ComparisonExporter;
import com.lapx.service.ComparisonService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/compare")
@RequiredArgsConstructor
public class ComparisonController {

    private final ComparisonService comparisonService;

    /** /api/compare?ids=12,57 */
    @GetMapping
    public ComparisonDto compare(@RequestParam List<Long> ids) {
        return comparisonService.compare(ids);
    }

    /** /api/compare/export?ids=12,57&format=pdf */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam List<Long> ids, @RequestParam(defaultValue = "csv") String format) {
        ComparisonExporter exporter = comparisonService.exporter(format);
        byte[] body = exporter.export(comparisonService.compare(ids));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"lapx-comparison." + exporter.fileExtension() + "\"")
                .contentType(MediaType.parseMediaType(exporter.contentType()))
                .body(body);
    }
}
