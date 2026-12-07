package com.lapx.pipeline;

import com.lapx.regex.DataValidator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the four crawlers' CSV files. Each crawler uses its own column names, e.g.
 * <pre>
 *   Canada Computers: Category, Product Name, Price, Product URL
 *   Newegg / PC Canada: Item ID, Title, Price, Shipping, Product Link
 *   HomeGadgets:       Title, Price, PageNumber, URL
 * </pre>
 * Columns are found by name (case-insensitive aliases), and the retailer of each row is taken from the
 * product URL's domain, because Newegg and PC Canada files share the same header.
 */
public final class RawCsvReader {

    private RawCsvReader() {}

    private static final List<String> TITLE = List.of("title", "product name", "name");
    private static final List<String> PRICE = List.of("price");
    private static final List<String> URL = List.of("product link", "product url", "url", "link");
    private static final List<String> ID = List.of("item id", "product id", "sku");
    private static final List<String> CATEGORY = List.of("category");
    private static final List<String> SHIPPING = List.of("shipping");

    /** Dates in file names: 2026-11-25, 2026_11_26, 20261125 */
    private static final Pattern DATE_IN_NAME = Pattern.compile("(20\\d{2})[-_]?(\\d{2})[-_]?(\\d{2})");

    public static List<RawRow> read(Path file) throws IOException {
        LocalDate crawledAt = dateOf(file);
        List<RawRow> rows = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVParser csv = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true)
                     .setIgnoreSurroundingSpaces(true).setAllowMissingColumnNames(true).build().parse(reader)) {
            Map<String, Integer> header = csv.getHeaderMap();
            String title = column(header, TITLE), price = column(header, PRICE), url = column(header, URL);
            if (title == null || price == null || url == null) {
                throw new IOException(file.getFileName() + ": needs a title, price and URL column, found " + header.keySet());
            }
            String id = column(header, ID), category = column(header, CATEGORY), shipping = column(header, SHIPPING);

            for (CSVRecord r : csv) {
                String u = get(r, url);
                rows.add(new RawRow(file.getFileName().toString(), r.getRecordNumber() + 1, DataValidator.siteOf(u),
                        get(r, id), get(r, category), get(r, title), get(r, price), get(r, shipping), u, crawledAt));
            }
        }
        return rows;
    }

    /** First header that matches one of the aliases (ignoring case and BOM). */
    private static String column(Map<String, Integer> header, List<String> aliases) {
        for (String alias : aliases) {
            for (String h : header.keySet()) {
                if (h != null && h.replace("﻿", "").trim().toLowerCase(Locale.ROOT).equals(alias)) return h;
            }
        }
        return null;
    }

    private static String get(CSVRecord r, String column) {
        if (column == null || !r.isMapped(column) || !r.isSet(column)) return null;
        String v = r.get(column);
        return v == null || v.isBlank() ? null : v;
    }

    private static LocalDate dateOf(Path file) throws IOException {
        Matcher m = DATE_IN_NAME.matcher(file.getFileName().toString());
        if (m.find()) {
            try {
                return LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
            } catch (Exception ignored) { /* not a real date */ }
        }
        return Files.getLastModifiedTime(file).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
