package com.lapx.pipeline;

import com.lapx.entity.Laptop;
import com.lapx.regex.SpecExtractor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Merges the crawlers' CSV files into one clean CSV (no database needed):
 * <ol>
 *   <li>read every file ({@link RawCsvReader}) - each crawler's columns mapped to common fields</li>
 *   <li><b>data validation with regex</b> ({@link RowValidator}) - bad rows go to a *_rejected.csv with the reason</li>
 *   <li><b>finding patterns with regex</b> ({@link SpecExtractor}) - brand, CPU, RAM, storage, screen, GPU, OS from titles</li>
 *   <li>remove duplicate URLs, group the same laptop across sites, write data/processed/lapx_merged_&lt;time&gt;.csv</li>
 * </ol>
 * Run with scripts/merge-csv.sh. Arguments: {@code <outputDir> <input.csv | inputDir>...}
 */
public final class MergeTool {

    private static final Map<String, String> ID_PREFIX = Map.of(
            "Canada Computers", "CC", "Newegg", "NE", "PC Canada", "PC", "HomeGadgets", "HG");
    private static final Map<String, String> DOMAIN = Map.of(
            "Canada Computers", "canadacomputers.com", "Newegg", "newegg.ca", "PC Canada", "pc-canada.com", "HomeGadgets", "homegadgets.ca");
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    /** A merged laptop plus the crawled values that have no column in the laptops table. */
    private record Entry(Laptop laptop, String category, String titleRaw) {}

    /** Summary printed at the end. */
    public record Result(Path mergedFile, Path rejectedFile, int rowsRead, int merged, int duplicates,
                         Map<String, Integer> rejectReasons, Map<String, int[]> perSite,
                         Map<String, Integer> patternsFound, int multiSiteGroups) {}

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("Usage: MergeTool <outputDir> <input.csv | inputDir>...");
            System.exit(2);
        }
        List<Path> inputs = inputFiles(List.of(args).subList(1, args.length));
        if (inputs.isEmpty()) {
            System.err.println("No CSV files found in " + List.of(args).subList(1, args.length));
            System.exit(1);
        }
        Result r = merge(inputs, Path.of(args[0]));
        System.out.println(report(r));
    }

    public static Result merge(List<Path> inputs, Path outputDir) throws IOException {
        Map<String, Integer> reasons = new TreeMap<>();
        Map<String, int[]> perSite = new TreeMap<>();            // site -> [read, merged, rejected, duplicates]
        Map<SpecExtractor.Found, Integer> found = new EnumMap<>(SpecExtractor.Found.class);
        List<List<String>> rejected = new ArrayList<>();
        Map<String, Entry> byUrl = new LinkedHashMap<>();
        int read = 0, duplicates = 0;

        for (Path file : inputs) {
            List<RawRow> rows = RawCsvReader.read(file);
            System.out.printf("Read %5d rows  %s%n", rows.size(), file.getFileName());
            for (RawRow raw : rows) {
                read++;
                int[] stats = perSite.computeIfAbsent(Objects.requireNonNullElse(raw.site(), "(unknown)"), k -> new int[4]);
                stats[0]++;

                // 1. data validation with regular expressions
                RowValidator.Result v = RowValidator.validate(raw);
                if (!v.valid()) { reject(raw, v.rejectReason(), reasons, rejected); stats[2]++; continue; }
                RowValidator.ValidRow row = v.row();

                String key = row.url().toLowerCase(Locale.ROOT);
                if (byUrl.containsKey(key)) { duplicates++; stats[3]++; continue; }

                // 2. finding patterns with regular expressions
                Laptop l = toLaptop(row);
                Set<SpecExtractor.Found> specs = SpecExtractor.extract(l, row.title());
                if (!SpecExtractor.looksLikeLaptop(l)) {
                    reject(raw, "no laptop specs found in title", reasons, rejected);
                    stats[2]++;
                    continue;
                }
                specs.forEach(f -> found.merge(f, 1, Integer::sum));
                byUrl.put(key, new Entry(l, row.category(), row.titleRaw()));
                stats[1]++;
            }
        }

        List<Entry> entries = new ArrayList<>(byUrl.values());
        List<Laptop> laptops = entries.stream().map(Entry::laptop).toList();
        assignIds(laptops);
        int multiSiteGroups = assignGroups(laptops);

        Files.createDirectories(outputDir);
        String ts = LocalDateTime.now().format(FILE_TS);
        Path merged = outputDir.resolve("lapx_merged_" + ts + ".csv");
        writeMerged(merged, entries);
        Path rejectedFile = rejected.isEmpty() ? null : outputDir.resolve("lapx_merged_" + ts + "_rejected.csv");
        if (rejectedFile != null) writeRejected(rejectedFile, rejected);

        Map<String, Integer> patterns = new LinkedHashMap<>();
        for (SpecExtractor.Found f : SpecExtractor.Found.values()) patterns.put(f.name(), found.getOrDefault(f, 0));
        return new Result(merged, rejectedFile, read, laptops.size(), duplicates, reasons, perSite, patterns, multiSiteGroups);
    }

    // ---------------------------------------------------------------- building rows

    private static Laptop toLaptop(RowValidator.ValidRow row) {
        BigDecimal total = row.shipping() == null ? null : row.price().add(row.shipping());
        return Laptop.builder()
                .sourceSite(row.site())
                .sourceDomain(DOMAIN.get(row.site()))
                .sourceProductId(row.productId())
                .title(row.title())
                .priceCad(row.price())
                .shippingCad(row.shipping())
                .totalPriceCad(total)
                .productUrl(row.url())
                .scrapedDate(row.crawledAt())
                .segment(segment(row.category(), row.title()))
                .build();
    }

    /** Stable id per URL: site prefix + 8 hex digits of the URL hash, e.g. NE-3FA92C01. */
    private static void assignIds(List<Laptop> laptops) {
        Set<String> taken = new HashSet<>();
        for (Laptop l : laptops) {
            String base = ID_PREFIX.get(l.getSourceSite()) + "-"
                    + String.format("%08X", l.getProductUrl().toLowerCase(Locale.ROOT).hashCode());
            String id = base;
            for (int i = 2; !taken.add(id); i++) id = base + "-" + i;
            l.setLapxId(id);
        }
    }

    /**
     * Same laptop on different sites = same brand, series, CPU, RAM, storage, screen and condition.
     * Rows missing brand/CPU/RAM/storage are not grouped (the key would be too vague).
     * @return number of groups that span 2+ sites
     */
    private static int assignGroups(List<Laptop> laptops) {
        for (Laptop l : laptops) {
            boolean specific = l.getBrand() != null && l.getCpuModel() != null && l.getRamGb() != null && l.getStorageGb() != null;
            String key = specific ? matchKey(l) : "url:" + l.getProductUrl().toLowerCase(Locale.ROOT);
            l.setMatchKey(specific ? key : null);
            l.setGroupId("G" + String.format("%08x", key.hashCode()));
        }
        Map<String, List<Laptop>> groups = laptops.stream().collect(Collectors.groupingBy(Laptop::getGroupId, LinkedHashMap::new, Collectors.toList()));
        return (int) groups.values().stream().filter(g -> g.stream().map(Laptop::getSourceSite).distinct().count() > 1).count();
    }

    static String matchKey(Laptop l) {
        return Stream.of(l.getBrand(), l.getSeries(), l.getCpuModel(), str(l.getRamGb()), str(l.getStorageGb()),
                        l.getScreenIn() == null ? null : l.getScreenIn().stripTrailingZeros().toPlainString(), l.getCondition())
                .map(v -> v == null ? "" : v.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9.]", ""))
                .collect(Collectors.joining("|"));
    }

    private static String segment(String category, String title) {
        String text = ((category == null ? "" : category) + " " + title).toLowerCase(Locale.ROOT);
        if (text.contains("gaming") || text.matches(".*\\b(rtx|geforce|rog|legion|omen|predator|nitro|katana|tuf)\\b.*")) return "Gaming";
        if (text.contains("business") || text.matches(".*\\b(thinkpad|latitude|elitebook|probook|expertbook|travelmate)\\b.*")) return "Business";
        if (text.contains("chromebook")) return "Chromebook";
        return "Everyday";
    }

    // ---------------------------------------------------------------- writing

    private static void writeMerged(Path file, List<Entry> entries) throws IOException {
        Map<String, List<Laptop>> groups = entries.stream().map(Entry::laptop).collect(Collectors.groupingBy(Laptop::getGroupId));
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
             CSVPrinter csv = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(MergedCsvFormat.HEADERS).build())) {
            for (Entry e : entries) {
                Laptop l = e.laptop();
                List<Laptop> g = groups.get(l.getGroupId());
                BigDecimal min = g.stream().map(Laptop::getPriceCad).min(BigDecimal::compareTo).orElse(l.getPriceCad());
                csv.printRecord(l.getLapxId(), l.getSourceSite(), l.getSourceDomain(), l.getSourceProductId(), e.category(),
                        l.getTitle(), e.titleRaw(), l.getBrand(), l.getSeries(), l.getCondition(), l.getSegment(),
                        l.getPriceCad(), l.getShippingCad(), l.getTotalPriceCad(),
                        l.getCpuBrand(), l.getCpuFamily(), l.getCpuModel(), l.getCpuTier(), l.getGpuModel(), l.getGpuType(),
                        l.getRamGb(), l.getStorageGb(), l.getStorageType(), l.getScreenIn(), l.getResolution(),
                        l.getTouchscreen(), l.getOs(), l.getProductUrl(), l.getScrapedDate(), l.getMatchKey(), l.getGroupId(),
                        g.size(), g.stream().map(Laptop::getSourceSite).distinct().count(), min,
                        l.getPriceCad().compareTo(min) == 0, searchText(l));
            }
        }
    }

    private static void writeRejected(Path file, List<List<String>> rows) throws IOException {
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
             CSVPrinter csv = new CSVPrinter(w, CSVFormat.DEFAULT.builder()
                     .setHeader("source_file", "line", "site", "title", "price", "url", "reject_reason").build())) {
            for (List<String> r : rows) csv.printRecord(r);
        }
    }

    private static void reject(RawRow raw, String reason, Map<String, Integer> reasons, List<List<String>> out) {
        reasons.merge(reason, 1, Integer::sum);
        out.add(List.of(raw.sourceFile(), String.valueOf(raw.line()), Objects.toString(raw.site(), ""),
                Objects.toString(raw.title(), ""), Objects.toString(raw.price(), ""), Objects.toString(raw.url(), ""), reason));
    }

    /** Lower-case text the search engine indexes: title + normalised specs ("16gb ram 512gb ssd"). */
    private static String searchText(Laptop l) {
        return Stream.of(l.getTitle(), l.getBrand(), l.getSeries(), l.getCpuModel(), l.getOs(), l.getSegment(), l.getCondition(),
                        l.getRamGb() == null ? null : l.getRamGb() + "gb ram",
                        l.getStorageGb() == null ? null : l.getStorageGb() + "gb " + Objects.toString(l.getStorageType(), ""))
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" ")).toLowerCase(Locale.ROOT).trim();
    }

    // ---------------------------------------------------------------- report / helpers

    public static String report(Result r) {
        StringBuilder sb = new StringBuilder("\n======================== LapX CSV merge ========================\n");
        sb.append(String.format("%-18s %6s %7s %9s %11s%n", "Site", "read", "merged", "rejected", "duplicates"));
        r.perSite().forEach((site, s) -> sb.append(String.format("%-18s %6d %7d %9d %11d%n", site, s[0], s[1], s[2], s[3])));
        sb.append(String.format("%-18s %6d %7d %9d %11d%n", "TOTAL", r.rowsRead(), r.merged(),
                r.rejectReasons().values().stream().mapToInt(Integer::intValue).sum(), r.duplicates()));
        sb.append("\nRejected by regex validation / pattern check:\n");
        r.rejectReasons().forEach((k, v) -> sb.append(String.format("   %-46s %5d%n", k, v)));
        sb.append("\nSpecs found in titles (regex):\n");
        r.patternsFound().forEach((k, v) -> sb.append(String.format("   %-11s %5d / %d  (%.0f%%)%n", k, v, r.merged(), 100.0 * v / Math.max(1, r.merged()))));
        sb.append(String.format("%nLaptops sold on 2+ sites: %d groups%n", r.multiSiteGroups()));
        sb.append("\nMerged CSV:   ").append(r.mergedFile()).append('\n');
        if (r.rejectedFile() != null) sb.append("Rejected CSV: ").append(r.rejectedFile()).append('\n');
        sb.append("Next: ./scripts/load-db.sh ").append(r.mergedFile()).append('\n');
        sb.append("================================================================\n");
        return sb.toString();
    }

    private static List<Path> inputFiles(Collection<String> args) throws IOException {
        List<Path> files = new ArrayList<>();
        for (String a : args) {
            Path p = Path.of(a);
            if (Files.isDirectory(p)) {
                try (Stream<Path> s = Files.list(p)) {
                    s.filter(f -> f.toString().toLowerCase(Locale.ROOT).endsWith(".csv")).sorted().forEach(files::add);
                }
            } else if (Files.isRegularFile(p)) {
                files.add(p);
            }
        }
        return files;
    }

    private static String str(Integer i) {
        return i == null ? null : i.toString();
    }
}
