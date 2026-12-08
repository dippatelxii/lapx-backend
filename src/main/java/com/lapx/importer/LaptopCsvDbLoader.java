package com.lapx.importer;

import com.lapx.entity.Laptop;
import com.lapx.loader.CsvLaptopLoader;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Stores a merged CSV (output of scripts/merge-csv.sh) in the laptops table.
 * <ul>
 *   <li><b>upsert</b> (default): a product URL already in the DB gets the new price, title, date and group;
 *       spec columns are only filled where empty. New URLs are inserted. Wishlists stay intact.</li>
 *   <li><b>replace</b>: the table is emptied first (this also removes wishlist / recently-viewed rows that
 *       pointed to the old laptops), then every row is inserted.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LaptopCsvDbLoader {

    private final LaptopRepository laptopRepository;

    @Transactional
    public LoadReport load(Path file, boolean replace) throws IOException {
        long start = System.currentTimeMillis();
        if (!Files.isRegularFile(file)) throw new IOException("File not found: " + file.toAbsolutePath());

        long deleted = 0;
        if (replace) {
            deleted = laptopRepository.count();
            laptopRepository.deleteAllInBatch();
        }
        Map<String, Laptop> byUrl = new HashMap<>();
        Set<String> lapxIds = new HashSet<>();
        for (Laptop l : laptopRepository.findAll()) {
            if (l.getProductUrl() != null) byUrl.putIfAbsent(key(l.getProductUrl()), l);
            lapxIds.add(l.getLapxId());
        }

        int rows = 0, inserted = 0, updated = 0;
        List<Laptop> toSave = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVParser csv = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            for (String required : List.of("lapx_id", "source_site", "title", "product_url", "price_cad")) {
                if (!csv.getHeaderMap().containsKey(required)) {
                    throw new IOException("Not a merged LapX CSV (missing column '" + required + "'). Run scripts/merge-csv.sh first.");
                }
            }
            for (CSVRecord record : csv) {
                rows++;
                Laptop incoming = CsvLaptopLoader.map(record);
                if (incoming.getProductUrl() == null) continue;
                Laptop existing = byUrl.get(key(incoming.getProductUrl()));
                if (existing != null) {
                    update(existing, incoming);
                    toSave.add(existing);
                    updated++;
                } else {
                    String id = incoming.getLapxId();
                    for (int i = 2; !lapxIds.add(id); i++) id = incoming.getLapxId() + "-" + i;
                    incoming.setLapxId(id);
                    byUrl.put(key(incoming.getProductUrl()), incoming);
                    toSave.add(incoming);
                    inserted++;
                }
            }
        }
        laptopRepository.saveAll(toSave);
        laptopRepository.flush();
        LoadReport report = new LoadReport(file.toString(), replace, rows, inserted, updated, deleted,
                laptopRepository.count(), System.currentTimeMillis() - start);
        log.info("Loaded {}: inserted={}, updated={}", file, inserted, updated);
        return report;
    }

    /** Fresh crawl values always win; specs only fill gaps so curated values are not overwritten by regex guesses. */
    private static void update(Laptop t, Laptop n) {
        t.setTitle(n.getTitle());
        t.setPriceCad(n.getPriceCad());
        t.setShippingCad(n.getShippingCad());
        t.setTotalPriceCad(n.getTotalPriceCad());
        t.setScrapedDate(n.getScrapedDate());
        if (n.getSearchText() != null) t.setSearchText(n.getSearchText());
        // Grouping (same laptop across retailers) is computed by the merge over the whole file, so it always wins
        if (n.getGroupId() != null) { t.setGroupId(n.getGroupId()); t.setMatchKey(n.getMatchKey()); }
        if (t.getBrand() == null) t.setBrand(n.getBrand());
        if (t.getSeries() == null) t.setSeries(n.getSeries());
        if (t.getCondition() == null) t.setCondition(n.getCondition());
        if (t.getSegment() == null) t.setSegment(n.getSegment());
        if (t.getCpuFamily() == null) {
            t.setCpuBrand(n.getCpuBrand());
            t.setCpuFamily(n.getCpuFamily());
            t.setCpuModel(n.getCpuModel());
            t.setCpuTier(n.getCpuTier());
        }
        if (t.getGpuModel() == null) { t.setGpuModel(n.getGpuModel()); t.setGpuType(n.getGpuType()); }
        if (t.getRamGb() == null) t.setRamGb(n.getRamGb());
        if (t.getStorageGb() == null) { t.setStorageGb(n.getStorageGb()); t.setStorageType(n.getStorageType()); }
        if (t.getScreenIn() == null) t.setScreenIn(n.getScreenIn());
        if (t.getResolution() == null) t.setResolution(n.getResolution());
        if (t.getTouchscreen() == null) t.setTouchscreen(n.getTouchscreen());
        if (t.getOs() == null) t.setOs(n.getOs());
    }

    private static String key(String url) {
        return url.replaceAll("[?#].*$", "").toLowerCase(Locale.ROOT);
    }
}
