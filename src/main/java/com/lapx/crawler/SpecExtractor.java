package com.lapx.crawler;

import com.lapx.entity.Laptop;
import com.lapx.regex.PatternFinder;
import com.lapx.regex.SpecPattern;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fills a {@link Laptop}'s specs from free text (product title / description) with regular expressions.
 * Used by every site parser, so all retailers end up with the same normalised fields.
 */
public final class SpecExtractor {

    private SpecExtractor() {}

    public static final List<String> BRANDS = List.of("HP", "Lenovo", "Dell", "Microsoft", "ASUS", "Apple", "Acer",
            "MSI", "Samsung", "Panasonic", "Gigabyte", "Razer", "LG", "Dynabook", "Huawei", "Alienware", "Framework");

    private static final List<String> SERIES = List.of("ThinkPad", "ThinkBook", "IdeaPad", "Legion", "LOQ", "Yoga",
            "Vivobook", "Zenbook", "ROG", "TUF", "ExpertBook", "ProArt", "Inspiron", "Latitude", "XPS", "Vostro",
            "Precision", "Alienware", "Pavilion", "EliteBook", "ProBook", "OMEN", "Victus", "Envy", "Spectre", "ZBook",
            "OmniBook", "Aspire", "Swift", "Nitro", "Predator", "TravelMate", "Chromebook", "MacBook Air", "MacBook Pro",
            "Surface Laptop", "Surface Pro", "Galaxy Book", "Katana", "Cyborg", "Stealth", "Raider", "Prestige",
            "Modern", "Thin", "Aero", "Aorus", "Blade", "Gram", "Toughbook");

    private static final Pattern STORAGE = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?)\\s?(TB|GB)\\s?(?:(?:PCIe|NVMe|M\\.2|Gen\\s?\\d)\\s?)*(SSD|HDD|eMMC|UFS)?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern RAM = Pattern.compile(
            "\\b(\\d{1,2}|128)\\s?GB\\b(?!\\s?(?:SSD|HDD|eMMC|NVMe|PCIe|UFS|storage))", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCREEN = Pattern.compile(
            "\\b(1[0-8](?:\\.\\d)?)\\s?(?:\"|''|”|-?\\s?inch(?:es)?\\b|in\\b|po\\b)", Pattern.CASE_INSENSITIVE);
    private static final Pattern INTEL = Pattern.compile(
            "\\b(?:Intel\\s)?(?:Core\\s?)?(i[3579])[-\\s]?(\\d{4,5}[A-Z]{0,2})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern INTEL_ULTRA = Pattern.compile(
            "\\bCore\\s?Ultra\\s?([579])[-\\s]?(\\d{3}[A-Z]{0,2})?\\b|\\bUltra\\s?([579])\\s(\\d{3}[A-Z]{0,2})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern INTEL_CORE_N = Pattern.compile("\\bCore\\s([357])\\s(\\d{3}[A-Z]{0,2})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern RYZEN = Pattern.compile(
            "\\bRyzen\\s?(AI\\s)?([3579])\\s?(?:PRO\\s)?(?:HX\\s)?(\\d{3,4}[A-Z]{0,2})?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern APPLE = Pattern.compile("\\bM([1-5])(?:\\s(Pro|Max))?\\b");
    private static final Pattern SNAPDRAGON = Pattern.compile("\\bSnapdragon\\s?(X\\d?)\\s?(Elite|Plus)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern LOW_END = Pattern.compile("\\b(Celeron|Pentium|Athlon|N\\d{3,4}|MediaTek\\s\\w+)\\b", Pattern.CASE_INSENSITIVE);

    public static void enrich(Laptop l, String text) {
        if (text == null) return;
        String t = text.replace(' ', ' ');

        if (l.getBrand() == null) l.setBrand(brand(t));
        if (l.getSeries() == null) l.setSeries(series(t));
        cpu(l, t);

        // storage first, so its number is not mistaken for RAM
        Matcher sm = STORAGE.matcher(t);
        int storageStart = -1;
        while (sm.find()) {
            double v = Double.parseDouble(sm.group(1));
            int gb = (int) (sm.group(2).equalsIgnoreCase("TB") ? v * 1024 : v);
            if (gb >= 32 && (sm.group(3) != null || gb >= 128)) {
                l.setStorageGb(gb);
                l.setStorageType(sm.group(3) == null ? "SSD" : normaliseStorage(sm.group(3)));
                storageStart = sm.start();
                break;
            }
        }
        Matcher rm = RAM.matcher(t);
        while (rm.find()) {
            if (rm.start() == storageStart) continue;
            int gb = Integer.parseInt(rm.group(1));
            if (gb >= 2 && gb <= 128) { l.setRamGb(gb); break; }
        }
        Matcher sc = SCREEN.matcher(t);
        if (sc.find()) l.setScreenIn(new BigDecimal(sc.group(1)));

        String gpu = PatternFinder.findFirst(SpecPattern.GPU, t);
        if (gpu != null) {
            l.setGpuModel(gpu);
            l.setGpuType(gpu.toUpperCase(Locale.ROOT).matches(".*(RTX|GTX|RX\\s?\\d).*") ? "Dedicated" : "Integrated");
        }
        String res = PatternFinder.findFirst(SpecPattern.RESOLUTION, t);
        if (res != null) l.setResolution(res.toUpperCase(Locale.ROOT));
        String os = PatternFinder.findFirst(SpecPattern.OPERATING_SYSTEM, t);
        if (os != null) l.setOs(normaliseOs(os));
        if (l.getTouchscreen() == null) l.setTouchscreen(t.toLowerCase(Locale.ROOT).matches(".*\\b(touch|touchscreen|2-in-1|x360|flip)\\b.*"));

        if (l.getCondition() == null) {
            String lower = t.toLowerCase(Locale.ROOT);
            l.setCondition(lower.contains("refurb") ? "Refurbished" : lower.contains("open box") ? "Open Box" : "New");
        }
    }

    /** True when enough laptop specs were found - filters out bags, docks and other accessories. */
    public static boolean looksLikeLaptop(Laptop l) {
        return l.getCpuFamily() != null || (l.getRamGb() != null && l.getStorageGb() != null);
    }

    private static void cpu(Laptop l, String t) {
        Matcher m;
        if ((m = INTEL_ULTRA.matcher(t)).find()) {
            String tier = m.group(1) != null ? m.group(1) : m.group(3);
            String num = m.group(1) != null ? m.group(2) : m.group(4);
            set(l, "Intel", "Core Ultra " + tier, num == null ? null : "Core Ultra " + tier + " " + num.toUpperCase(), Integer.parseInt(tier));
        } else if ((m = INTEL.matcher(t)).find()) {
            String fam = m.group(1).toLowerCase(Locale.ROOT);
            set(l, "Intel", "Core " + fam, "Core " + fam + "-" + m.group(2).toUpperCase(), fam.charAt(1) - '0');
        } else if ((m = INTEL_CORE_N.matcher(t)).find()) {
            set(l, "Intel", "Core " + m.group(1), "Core " + m.group(1) + " " + m.group(2).toUpperCase(), Integer.parseInt(m.group(1)));
        } else if ((m = RYZEN.matcher(t)).find()) {
            String ai = m.group(1) != null ? "AI " : "";
            String fam = "Ryzen " + ai + m.group(2);
            set(l, "AMD", fam, m.group(3) == null ? fam : fam + " " + m.group(3).toUpperCase(), Integer.parseInt(m.group(2)));
        } else if ((m = SNAPDRAGON.matcher(t)).find()) {
            String fam = "Snapdragon " + m.group(1).toUpperCase() + " " + capitalise(m.group(2));
            set(l, "Qualcomm", fam, fam, m.group(2).equalsIgnoreCase("Elite") ? 7 : 5);
        } else if (t.toLowerCase(Locale.ROOT).contains("macbook") && (m = APPLE.matcher(t)).find()) {
            String fam = "Apple M" + m.group(1);
            String model = m.group(2) == null ? fam : fam + " " + m.group(2);
            set(l, "Apple", fam, model, m.group(2) == null ? 5 : m.group(2).equals("Pro") ? 7 : 9);
        } else if ((m = LOW_END.matcher(t)).find()) {
            String g = m.group(1);
            String fam = g.matches("(?i)N\\d+") ? "Intel N-series" : capitalise(g.split("\\s")[0]);
            set(l, g.toLowerCase().startsWith("athlon") ? "AMD" : g.toLowerCase().startsWith("mediatek") ? "MediaTek" : "Intel",
                    fam, g, 2);
        }
    }

    private static void set(Laptop l, String brand, String family, String model, int tier) {
        l.setCpuBrand(brand);
        l.setCpuFamily(family);
        l.setCpuModel(model);
        l.setCpuTier(tier);
    }

    private static String brand(String t) {
        String lower = t.toLowerCase(Locale.ROOT);
        for (String b : BRANDS) {
            if (Pattern.compile("\\b" + Pattern.quote(b.toLowerCase(Locale.ROOT)) + "\\b").matcher(lower).find()) {
                return b.equals("Alienware") ? "Dell" : b;
            }
        }
        if (lower.contains("macbook")) return "Apple";
        if (lower.contains("surface")) return "Microsoft";
        return null;
    }

    private static String series(String t) {
        String lower = t.toLowerCase(Locale.ROOT);
        for (String s : SERIES) if (lower.contains(s.toLowerCase(Locale.ROOT))) return s;
        return null;
    }

    private static String normaliseStorage(String s) {
        return s.equalsIgnoreCase("emmc") ? "eMMC" : s.toUpperCase(Locale.ROOT);
    }

    private static String normaliseOs(String os) {
        String o = os.toLowerCase(Locale.ROOT).replace(" ", "");
        if (o.startsWith("win11") || o.startsWith("windows11")) return o.endsWith("p") || o.contains("pro") ? "Windows 11 Pro" : "Windows 11 Home";
        if (o.startsWith("win10") || o.startsWith("windows10")) return o.endsWith("p") || o.contains("pro") ? "Windows 10 Pro" : "Windows 10";
        if (o.contains("chrome")) return "ChromeOS";
        if (o.contains("macos")) return "macOS";
        return os;
    }

    private static String capitalise(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.ROOT);
    }
}
