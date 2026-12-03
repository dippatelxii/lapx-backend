package com.lapx.service;

import com.lapx.dto.response.ComparisonDto;
import com.lapx.dto.response.LaptopDto;
import com.lapx.entity.Laptop;
import com.lapx.exception.BadRequestException;
import com.lapx.export.ComparisonExporter;
import com.lapx.export.CsvComparisonExporter;
import com.lapx.export.PdfComparisonExporter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** OPTIONAL FEATURE: Compare two laptops side by side + export the comparison as CSV/PDF. */
@Service
@RequiredArgsConstructor
public class ComparisonService {

    private final LaptopService laptopService;
    private final CsvComparisonExporter csvExporter;
    private final PdfComparisonExporter pdfExporter;

    @Transactional(readOnly = true)
    public ComparisonDto compare(List<Long> ids) {
        if (ids == null || ids.size() != 2) throw new BadRequestException("Select exactly 2 laptops to compare");
        if (ids.get(0).equals(ids.get(1))) throw new BadRequestException("Select 2 different laptops");
        List<Laptop> laptops = laptopService.getEntities(ids);

        Map<String, List<String>> rows = new LinkedHashMap<>();
        row(rows, laptops, "Price (CAD)", l -> money(l.getPriceCad()));
        row(rows, laptops, "Lowest price across retailers", l -> money(laptopService.lowestPrice(l)));
        row(rows, laptops, "Retailer", Laptop::getSourceSite);
        row(rows, laptops, "Brand", Laptop::getBrand);
        row(rows, laptops, "Series", Laptop::getSeries);
        row(rows, laptops, "Model", Laptop::getModel);
        row(rows, laptops, "Condition", Laptop::getCondition);
        row(rows, laptops, "Segment", Laptop::getSegment);
        row(rows, laptops, "Form factor", Laptop::getFormFactor);
        row(rows, laptops, "Processor", Laptop::getCpuModel);
        row(rows, laptops, "Processor family", Laptop::getCpuFamily);
        row(rows, laptops, "Graphics", l -> join(l.getGpuModel(), l.getGpuType()));
        row(rows, laptops, "RAM", l -> l.getRamGb() == null ? null : l.getRamGb() + " GB");
        row(rows, laptops, "Storage", l -> l.getStorageGb() == null ? null
                : storage(l.getStorageGb()) + (l.getStorageType() == null ? "" : " " + l.getStorageType()));
        row(rows, laptops, "Screen size", l -> l.getScreenIn() == null ? null : l.getScreenIn() + "\"");
        row(rows, laptops, "Resolution", Laptop::getResolution);
        row(rows, laptops, "Panel", Laptop::getPanelType);
        row(rows, laptops, "Touchscreen", l -> l.getTouchscreen() == null ? null : l.getTouchscreen() ? "Yes" : "No");
        row(rows, laptops, "Operating system", Laptop::getOs);
        row(rows, laptops, "Release year", l -> l.getReleaseYear() == null ? null : l.getReleaseYear().toString());
        row(rows, laptops, "Product page", Laptop::getProductUrl);

        return new ComparisonDto(laptops.stream().map(LaptopDto::from).toList(), rows);
    }

    public ComparisonExporter exporter(String format) {
        return switch (format == null ? "csv" : format.toLowerCase()) {
            case "csv" -> csvExporter;
            case "pdf" -> pdfExporter;
            default -> throw new BadRequestException("Unsupported format: " + format + " (use csv or pdf)");
        };
    }

    private static void row(Map<String, List<String>> rows, List<Laptop> laptops, String name, Function<Laptop, String> f) {
        rows.put(name, laptops.stream().map(f).map(v -> v == null || v.isBlank() ? null : v).toList());
    }

    private static String money(BigDecimal v) {
        return v == null ? null : "$" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String storage(int gb) {
        return gb >= 1024 && gb % 1024 == 0 ? (gb / 1024) + " TB" : gb + " GB";
    }

    private static String join(String a, String b) {
        if (a == null) return b;
        return b == null ? a : a + " (" + b + ")";
    }
}
