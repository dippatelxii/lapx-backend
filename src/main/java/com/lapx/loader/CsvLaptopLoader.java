package com.lapx.loader;

import com.lapx.config.LapxProperties;
import com.lapx.entity.Laptop;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Imports the merged scraped CSV (data/lapx_laptops_merged.csv) into the laptops table. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsvLaptopLoader {

    private final LaptopRepository laptopRepository;
    private final LapxProperties properties;

    @Transactional
    public int loadIfEmpty() throws IOException {
        if (laptopRepository.count() > 0) {
            log.info("laptops table already populated, skipping CSV import");
            return 0;
        }
        Path path = Path.of(properties.data().csvPath());
        if (!Files.exists(path)) {
            log.warn("CSV not found at {}, skipping import", path.toAbsolutePath());
            return 0;
        }
        List<Laptop> batch = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser csv = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            for (CSVRecord r : csv) {
                batch.add(map(r));
            }
        }
        laptopRepository.saveAll(batch);
        log.info("Imported {} laptops from {}", batch.size(), path);
        return batch.size();
    }

    /** Maps one row of a merged CSV (lapx_laptops_merged.csv or data/processed/lapx_merged_*.csv) to a Laptop. */
    public static Laptop map(CSVRecord r) {
        return Laptop.builder()
                .lapxId(r.get("lapx_id"))
                .sourceSite(r.get("source_site"))
                .sourceDomain(str(r, "source_domain"))
                .sourceProductId(str(r, "source_product_id"))
                .title(r.get("title"))
                .brand(str(r, "brand"))
                .series(str(r, "series"))
                .model(str(r, "model"))
                .condition(str(r, "condition"))
                .segment(str(r, "segment"))
                .formFactor(str(r, "form_factor"))
                .priceCad(dec(r, "price_cad"))
                .shippingCad(dec(r, "shipping_cad"))
                .totalPriceCad(dec(r, "total_price_cad"))
                .cpuBrand(str(r, "cpu_brand"))
                .cpuFamily(str(r, "cpu_family"))
                .cpuModel(str(r, "cpu_model"))
                .cpuTier(integer(r, "cpu_tier"))
                .gpuModel(str(r, "gpu_model"))
                .gpuType(str(r, "gpu_type"))
                .ramGb(integer(r, "ram_gb"))
                .storageGb(integer(r, "storage_gb"))
                .storageType(str(r, "storage_type"))
                .screenIn(dec(r, "screen_in"))
                .resolution(str(r, "resolution"))
                .panelType(str(r, "panel_type"))
                .touchscreen(bool(r, "touchscreen"))
                .os(str(r, "os"))
                .releaseYear(integer(r, "release_year"))
                .productUrl(str(r, "product_url"))
                .scrapedDate(date(r, "scraped_date"))
                .matchKey(str(r, "match_key"))
                .groupId(str(r, "group_id"))
                .searchText(str(r, "search_text"))
                .build();
    }

    private static String str(CSVRecord r, String col) {
        String v = r.isMapped(col) ? r.get(col) : null;
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    private static BigDecimal dec(CSVRecord r, String col) {
        String v = str(r, col);
        try { return v == null ? null : new BigDecimal(v); } catch (NumberFormatException e) { return null; }
    }

    private static Integer integer(CSVRecord r, String col) {
        BigDecimal d = dec(r, col);
        return d == null ? null : d.intValue();
    }

    private static Boolean bool(CSVRecord r, String col) {
        String v = str(r, col);
        return v == null ? null : Boolean.parseBoolean(v);
    }

    private static LocalDate date(CSVRecord r, String col) {
        String v = str(r, col);
        try { return v == null ? null : LocalDate.parse(v.substring(0, Math.min(10, v.length()))); }
        catch (Exception e) { return null; }
    }
}
