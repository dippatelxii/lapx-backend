package com.lapx.pipeline;

import com.lapx.entity.Laptop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Finds the same laptop on different retailers (core feature: one product page with every store's price).
 *
 * <p>Two kinds of evidence, combined with union-find:
 * <ol>
 *   <li><b>Manufacturer part number</b> (most reliable): "21SX0039US" (Lenovo), "C0DP9UT#ABA" (HP),
 *       "MDHH4LL/A" (Apple), "X1502VA-DS51-CA" (ASUS), "NH.QZAAA.003" (Acer). Found in PC Canada's item id,
 *       in titles, and in Canada Computers / HomeGadgets product URLs. Region suffixes are removed
 *       (21SX0039US = 21SX0039CA, C0DP9UT#ABA = C0DP9UT#ABL), since they are the same configuration.</li>
 *   <li><b>Spec key</b>: same brand, series, CPU model, RAM, storage, screen, GPU and condition.</li>
 * </ol>
 *
 * <p>Safety rules, because a wrong match shows a wrong price:
 * <ul>
 *   <li>a part number seen with different RAM, storage, condition or GPU is a model family
 *       (e.g. Dell "PC14250"), not one configuration, and is ignored;</li>
 *   <li>two groups are never joined if that would mix different RAM, storage, condition or GPU values.</li>
 * </ul>
 */
public final class ProductMatcher {

    private ProductMatcher() {}

    /** A part number shared by more listings than this is a family code, not one product. */
    private static final int MAX_LISTINGS_PER_PART_NUMBER = 15;

    /** Codes that look like part numbers but are specs or product-line names. */
    private static final Pattern NOT_PART_NUMBER = Pattern.compile("""
            ^(
              i[3579]\\d{4,5}[a-z]{0,2}\\d? | \\d{4,5}[a-z]{1,2} | a\\d{1,2}\\d{4}[a-z]?   # CPUs: i7-13620H, 13620H, AMD A12-9800B
            | (core|ultra|ryzen|series|model|gen|rtx|gtx|rx|ddr|lpddr|gddr|win|windows|wifi|usb|pcie|nvme)\\w*
            | \\d+(gb|tb|hz|mhz|ghz|wh|mm|nm|mp|cell|core|cores|inch)\\w* | \\d+x\\d+ | \\d+(st|nd|rd|th)\\w*
            | (wqxga|wuxga|fhd|qhd|uhd|oled|area|flip|zenbook|vivobook|thinkpad|ideapad|elitebook|probook|omnibook|galaxy)\\w*
            | [a-z]{2}\\d{5}
            )$""", Pattern.COMMENTS);   // last line: Dell family codes (PC14250, DC14250, MC16250) cover many configurations
    /** Trailing segments that only name a region / keyboard: "-CA", "#ABA", "LL/A", "/A". */
    private static final Pattern REGION_SEGMENT = Pattern.compile("^(ca|us|cc|aba|abl|abc|ab|uc|ll|lla|a|c|fr|en|bil)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern HP_REGION_TAIL = Pattern.compile("(aba|abl|abc)$");
    private static final Pattern LENOVO_MTM = Pattern.compile("^(\\d{2}[a-z0-9]{2}\\d{4})(us|ca|cc|ch)$");
    private static final Pattern HP_SKU = Pattern.compile("^[a-z0-9]{5}(ut|ua|at|aa|uc|av)$");
    /** Apple: MDHH4LL/A, MDHH4C/A, MDHH4X/A -> same machine, different region. */
    private static final Pattern APPLE_PART = Pattern.compile("^(m[a-z0-9]{4})(ll|c|x|zp)a$");
    private static final Pattern WORD_SPLIT = Pattern.compile("[\\s,()|:;]+");
    private static final Pattern SEGMENT_SPLIT = Pattern.compile("[-/#_.]");
    private static final Pattern ALL_DIGITS_OR_LETTERS = Pattern.compile("^(\\d+|[a-z]+)$");

    /**
     * Assigns {@code matchKey} (spec key, null when too vague) and {@code groupId} to every laptop.
     * @return number of groups that span 2+ retailers
     */
    public static int assignGroups(List<Laptop> laptops) {
        int n = laptops.size();
        UnionFind uf = new UnionFind(laptops);

        // 1. part numbers
        Map<String, List<Integer>> byPart = new HashMap<>();
        List<Set<String>> parts = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Set<String> ps = partNumbers(laptops.get(i));
            parts.add(ps);
            for (String p : ps) byPart.computeIfAbsent(p, k -> new ArrayList<>()).add(i);
        }
        Set<String> productParts = new HashSet<>();
        byPart.forEach((part, ids) -> {
            if (ids.size() > MAX_LISTINGS_PER_PART_NUMBER) return;
            if (!consistent(ids.stream().map(laptops::get).toList())) return;   // a family code, not one product
            productParts.add(part);
            for (int i = 1; i < ids.size(); i++) uf.union(ids.get(0), ids.get(i), false);
        });
        // only codes that identify one product count when comparing groups below
        for (int i = 0; i < n; i++) {
            parts.get(i).retainAll(productParts);
            uf.addParts(i, parts.get(i));
        }

        // 2. spec key
        Map<String, Integer> firstBySpecKey = new HashMap<>();
        for (int i = 0; i < n; i++) {
            Laptop l = laptops.get(i);
            String key = specKey(l);
            l.setMatchKey(key);
            if (key == null) continue;
            Integer first = firstBySpecKey.putIfAbsent(key, i);
            if (first != null) uf.union(first, i, true);
        }

        // 3. group id: stable hash of the group's smallest product URL
        Map<Integer, List<Laptop>> groups = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) groups.computeIfAbsent(uf.find(i), k -> new ArrayList<>()).add(laptops.get(i));
        int multiSite = 0;
        for (List<Laptop> g : groups.values()) {
            String anchor = g.stream().map(l -> l.getProductUrl().toLowerCase(Locale.ROOT)).min(String::compareTo).orElseThrow();
            String groupId = "G" + String.format("%08x", anchor.hashCode());
            g.forEach(l -> l.setGroupId(groupId));
            if (g.stream().map(Laptop::getSourceSite).distinct().count() > 1) multiSite++;
        }
        return multiSite;
    }

    /** A CPU model with a model number ("Ryzen 5 7535HS", "Apple M5 Pro"), not just a family ("Ryzen 5"). */
    private static final Pattern SPECIFIC_CPU = Pattern.compile(".*(\\d{3,}|apple m\\d).*", Pattern.CASE_INSENSITIVE);

    /** Spec key, or null when brand/CPU/RAM/storage are unknown or the CPU is only a family (the key would be too vague). */
    static String specKey(Laptop l) {
        if (l.getBrand() == null || l.getCpuModel() == null || l.getRamGb() == null || l.getStorageGb() == null) return null;
        if (!SPECIFIC_CPU.matcher(l.getCpuModel()).matches()) return null;
        return Stream.of(l.getBrand(), l.getSeries(), modelLine(l), l.getCpuModel(), String.valueOf(l.getRamGb()), String.valueOf(l.getStorageGb()),
                        l.getScreenIn() == null ? null : l.getScreenIn().stripTrailingZeros().toPlainString(),
                        l.getGpuModel(), l.getCondition())
                .map(v -> v == null ? "" : v.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9.]", ""))
                .collect(Collectors.joining("|"));
    }

    /** A screen size written after the series ("ThinkPad 16'", "MacBook Air 13.6\"") is not a model line. */
    private static final Pattern SIZE_WORD = Pattern.compile("^\\d{1,2}(\\.\\d)?(\"|''|'|”|-?inch(es)?|in)?$", Pattern.CASE_INSENSITIVE);

    /**
     * The model line inside a series: the word after the series name. "ThinkPad <b>T14s</b> Gen 6", "ProBook <b>4</b> G1i",
     * "ZBook <b>X</b> G1i", "EliteBook <b>840</b> G11". Empty when the title gives none. Without this, a ThinkPad E16
     * and a ThinkPad P16s with the same CPU/RAM/storage would look identical.
     */
    static String modelLine(Laptop l) {
        if (l.getSeries() == null || l.getTitle() == null) return "";
        var m = Pattern.compile("(?i)\\b" + Pattern.quote(l.getSeries()) + "\\s+(\\S+)").matcher(l.getTitle());
        if (!m.find()) return "";
        String word = m.group(1).replaceAll("[,()]+$", "");
        return SIZE_WORD.matcher(word).matches() ? "" : norm(word);
    }

    /** Normalised manufacturer part numbers found for this listing. */
    static Set<String> partNumbers(Laptop l) {
        Set<String> out = new LinkedHashSet<>();
        String site = Objects.toString(l.getSourceSite(), "");
        if (site.equals("PC Canada") && l.getSourceProductId() != null) add(out, l.getSourceProductId());
        if (l.getTitle() != null) {
            for (String w : WORD_SPLIT.split(l.getTitle())) add(out, w);
        }
        // Canada Computers / HomeGadgets put the part number in the URL slug: ...-win11h-x1502va-ds51-ca.html
        if ((site.equals("Canada Computers") || site.equals("HomeGadgets")) && l.getProductUrl() != null) {
            String url = l.getProductUrl().replaceAll("[?#].*$", "").replaceAll("/+$", "");
            String[] segs = url.substring(url.lastIndexOf('/') + 1).replaceAll("(?i)\\.html?$", "").split("-");
            for (int i = 0; i < segs.length; i++) {
                for (int j = i + 1; j <= Math.min(i + 3, segs.length); j++) {
                    if (j - i > 1 && !codeContinuation(segs, i + 1, j)) continue;
                    add(out, String.join("-", List.of(segs).subList(i, j)));
                }
            }
        }
        return out;
    }

    /** URL words that are specs: "32g", "512g", "11p", "r7", "ai", "g6" (Canada Computers "nb-tp-t14-amd-g6-ai-r7-32g-512g-11p"). */
    private static final Pattern SPEC_SEGMENT = Pattern.compile("^(\\d+[gtp]|r\\d|ai|g\\d{1,2}|amd|intel|nb|tp)$");

    /** Every part of a multi-part code is a short alphanumeric (X1502VA, DS51, P516512) or a region, never words/specs. */
    private static boolean codeContinuation(String[] segs, int from, int to) {
        if (SPEC_SEGMENT.matcher(norm(segs[from - 1])).matches()) return false;
        for (int k = from; k < to; k++) {
            if (SPEC_SEGMENT.matcher(norm(segs[k])).matches()) return false;
            String s = norm(segs[k]);
            if (REGION_SEGMENT.matcher(s).matches()) continue;
            if (NOT_PART_NUMBER.matcher(s).matches() || ALL_DIGITS_OR_LETTERS.matcher(s).matches()) return false;
        }
        return true;
    }

    private static void add(Set<String> out, String word) {
        String p = partNumber(word);
        if (p != null) out.add(p);
    }

    /** One word -> normalised part number, or null. "X1502VA-DS51-CA" -> x1502vads51, "MDHH4LL/A" -> apple:mdhh4. */
    static String partNumber(String word) {
        if (word == null || word.isBlank()) return null;
        String raw = norm(word);
        var apple = APPLE_PART.matcher(raw);
        if (apple.matches()) return "apple:" + apple.group(1);

        List<String> segs = new ArrayList<>();
        for (String s : SEGMENT_SPLIT.split(word)) if (!s.isEmpty()) segs.add(s);
        while (segs.size() > 1 && REGION_SEGMENT.matcher(segs.get(segs.size() - 1)).matches()) segs.remove(segs.size() - 1);

        String tok = HP_REGION_TAIL.matcher(norm(String.join("", segs))).replaceFirst("");
        tok = LENOVO_MTM.matcher(tok).replaceFirst("$1");
        if (tok.length() >= 10) tok = tok.replaceFirst("(ca|us)$", "");
        if (tok.length() < 5 || tok.length() > 20) return null;
        if (!tok.matches(".*[a-z].*") || NOT_PART_NUMBER.matcher(tok).matches()) return null;
        long digits = tok.chars().filter(Character::isDigit).count();
        boolean hpSku = HP_SKU.matcher(tok).matches();
        return hpSku || (tok.length() >= 7 && digits >= 3) ? tok : null;
    }

    /** True when the listings agree on every known RAM, storage, condition, GPU and CPU value. */
    private static boolean consistent(List<Laptop> ls) {
        return distinct(ls, l -> l.getBrand() == null ? null : l.getBrand().toLowerCase(Locale.ROOT)) <= 1
                && distinct(ls, Laptop::getRamGb) <= 1 && distinct(ls, Laptop::getStorageGb) <= 1
                && distinct(ls, Laptop::getCondition) <= 1 && distinct(ls, l -> gpu(l.getGpuModel())) <= 1
                && cpusCompatible(ls.stream().map(Laptop::getCpuModel).filter(Objects::nonNull).map(ProductMatcher::norm).collect(Collectors.toSet()));
    }

    /**
     * CPU names from different titles are compatible when one is a shorter form of the other
     * ("ryzenai7" / "ryzenai7450"), but "applem5pro" vs "applem5max" or "corei513420h" vs "corei713620h" are not.
     */
    private static boolean cpusCompatible(Set<String> cpus) {
        for (String a : cpus) for (String b : cpus) if (!a.startsWith(b) && !b.startsWith(a)) return false;
        return true;
    }

    private static long distinct(List<Laptop> ls, Function<Laptop, Object> f) {
        return ls.stream().map(f).filter(Objects::nonNull).distinct().count();
    }

    private static String gpu(String g) {
        return g == null ? null : norm(g);
    }

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /**
     * Union-find that refuses joins which would mix two configurations: different brand, RAM, storage, condition or GPU,
     * incompatible CPUs, screens more than 0.6" apart, or (for spec-key joins) different part numbers.
     */
    private static final class UnionFind {
        private static final double MAX_SCREEN_GAP = 0.6;
        private final int[] parent;
        private final List<Map<String, Set<Object>>> values = new ArrayList<>();
        private final List<Set<String>> cpus = new ArrayList<>();
        private final double[] minScreen, maxScreen;
        private final List<Set<String>> parts = new ArrayList<>();

        UnionFind(List<Laptop> laptops) {
            int n = laptops.size();
            parent = new int[n];
            minScreen = new double[n];
            maxScreen = new double[n];
            for (int i = 0; i < n; i++) {
                parent[i] = i;
                Laptop l = laptops.get(i);
                Map<String, Set<Object>> v = new HashMap<>();
                put(v, "brand", l.getBrand() == null ? null : l.getBrand().toLowerCase(Locale.ROOT));
                put(v, "ram", l.getRamGb());
                put(v, "storage", l.getStorageGb());
                put(v, "condition", l.getCondition());
                put(v, "gpu", gpu(l.getGpuModel()));
                values.add(v);
                Set<String> c = new HashSet<>();
                if (l.getCpuModel() != null) c.add(norm(l.getCpuModel()));
                cpus.add(c);
                minScreen[i] = l.getScreenIn() == null ? Double.NaN : l.getScreenIn().doubleValue();
                maxScreen[i] = minScreen[i];
                parts.add(new HashSet<>());
            }
        }

        void addParts(int i, Set<String> ps) {
            parts.get(find(i)).addAll(ps);
        }

        private static void put(Map<String, Set<Object>> v, String k, Object value) {
            Set<Object> s = new HashSet<>();
            if (value != null) s.add(value);
            v.put(k, s);
        }

        int find(int x) {
            while (parent[x] != x) { parent[x] = parent[parent[x]]; x = parent[x]; }
            return x;
        }

        /** @param bySpecs true for a spec-key join: then groups that each have part numbers must share one */
        void union(int a, int b, boolean bySpecs) {
            int ra = find(a), rb = find(b);
            if (ra == rb) return;
            Map<String, Set<Object>> va = values.get(ra), vb = values.get(rb);
            for (String k : va.keySet()) {
                Set<Object> merged = new HashSet<>(va.get(k));
                merged.addAll(vb.get(k));
                if (merged.size() > 1) return;
            }
            Set<String> mergedCpus = new HashSet<>(cpus.get(ra));
            mergedCpus.addAll(cpus.get(rb));
            if (!cpusCompatible(mergedCpus)) return;
            double lo = Math.min(nanTo(minScreen[ra], Double.MAX_VALUE), nanTo(minScreen[rb], Double.MAX_VALUE));
            double hi = Math.max(nanTo(maxScreen[ra], -1), nanTo(maxScreen[rb], -1));
            if (lo != Double.MAX_VALUE && hi - lo > MAX_SCREEN_GAP) return;
            if (bySpecs && !parts.get(ra).isEmpty() && !parts.get(rb).isEmpty()
                    && parts.get(ra).stream().noneMatch(parts.get(rb)::contains)) return;   // e.g. 21MV0009 vs 21V00002

            parent[ra] = rb;
            va.forEach((k, s) -> vb.get(k).addAll(s));
            cpus.get(rb).addAll(cpus.get(ra));
            if (lo != Double.MAX_VALUE) { minScreen[rb] = lo; maxScreen[rb] = hi; }
            parts.get(rb).addAll(parts.get(ra));
        }

        private static double nanTo(double v, double fallback) {
            return Double.isNaN(v) ? fallback : v;
        }
    }
}
