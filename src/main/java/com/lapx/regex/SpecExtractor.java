package com.lapx.regex;

import com.lapx.entity.Laptop;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MANDATORY FEATURE: Finding patterns using regular expressions.
 *
 * The crawlers only collect a title, a price and a URL. This class finds the laptop's specifications
 * inside the title with regular expressions and fills the {@link Laptop}'s columns
 * (brand, series, CPU, RAM, storage, screen, GPU, resolution, OS, touchscreen, condition).
 */
public final class SpecExtractor {

    private SpecExtractor() {}

    /** Which spec groups a pattern was found for - reported by the import script. */
    public enum Found { BRAND, SERIES, CPU, RAM, STORAGE, SCREEN, GPU, RESOLUTION, OS }

    public static final List<String> BRANDS = List.of("HP", "Lenovo", "Dell", "Microsoft", "ASUS", "Apple", "Acer",
            "MSI", "Samsung", "Panasonic", "Gigabyte", "Razer", "LG", "Dynabook", "Huawei", "Alienware", "Framework", "Durabook");

    private static final List<String> SERIES = List.of("ThinkPad", "ThinkBook", "IdeaPad", "Legion", "LOQ", "Yoga",
            "Vivobook", "Zenbook", "ROG", "TUF", "ExpertBook", "ProArt", "Inspiron", "Latitude", "XPS", "Vostro",
            "Precision", "Alienware", "Pavilion", "EliteBook", "ProBook", "OMEN", "Victus", "Envy", "Spectre", "ZBook",
            "OmniBook", "Dragonfly", "Aspire", "Swift", "Nitro", "Predator", "TravelMate", "Chromebook", "MacBook Air",
            "MacBook Pro", "Surface Laptop", "Surface Pro", "Galaxy Book", "Katana", "Cyborg", "Stealth", "Raider",
            "Prestige", "Modern", "Thin", "Aero", "Aorus", "Blade", "Gram", "Toughbook", "Spin", "Gateway", "Galaxy Chromebook");

    /** "512GB SSD", "1TB NVMe", "256G", "1 TB HDD", "480GBSSD", "32 GB Flash Memory" */
    static final Pattern STORAGE = Pattern.compile(
            "(?<![\\d.])(\\d+(?:\\.\\d+)?)\\s?(TB|GB?|T)(?:\\b|(?=SSD|HDD))\\s?(?:(?:PCIe|NVMe|M\\.2|Gen\\s?\\d)\\s?)*(SSD|HDD|eMMC|UFS|Flash)?",
            Pattern.CASE_INSENSITIVE);
    /** "16GB", "16 GB DDR5", "8G", "8.0GB", "4.8g16gb" (PC Canada) - not followed by a storage word. */
    static final Pattern RAM = Pattern.compile(
            "(?<![\\d.])(\\d{1,3})(?:\\.0)?\\s?G(?:B)?\\b(?!\\s?(?:SSD|HDD|eMMC|NVMe|PCIe|UFS|storage|flash))", Pattern.CASE_INSENSITIVE);
    static final Pattern SCREEN = Pattern.compile(
            "(?<![\\d.])(1[0-8](?:\\.\\d)?)\\s?(?:\"|''|'|”|-?\\s?inch(?:es)?\\b|in\\b)", Pattern.CASE_INSENSITIVE);
    static final Pattern INTEL = Pattern.compile(
            "\\b(?:Intel\\s)?(?:Core\\s?)?(i[3579])\\s?-?\\s?(\\d{4,5}[A-Z]{0,2}\\d?)\\b", Pattern.CASE_INSENSITIVE);
    /** "Core i5 4th Gen 4310M", "Intel Core i7 10th Gen i7-10610U" */
    static final Pattern INTEL_GEN = Pattern.compile(
            "\\b(i[3579])\\s\\d{1,2}(?:st|nd|rd|th)\\sGen\\s(?:i[3579]-)?(\\d{4,5}[A-Z]{0,2}\\d?)\\b", Pattern.CASE_INSENSITIVE);
    static final Pattern INTEL_ULTRA = Pattern.compile(
            "\\b(?:Core\\s?)?Ultra\\s?([579])[-\\s]?(\\d{3}[A-Z]{0,2})?\\b", Pattern.CASE_INSENSITIVE);
    static final Pattern INTEL_CORE_N = Pattern.compile("\\bCore\\s([357])[-\\s](\\d{3}[A-Z]{0,2})\\b", Pattern.CASE_INSENSITIVE);
    /** "Ryzen 7 7735HS", "Ryzen 7-7730U", "Ryzen AI 9 HX 370", "Ryzen AI9 HX 370", "Ryzen 7 AI 350", "Ryzen AI 7, 445", "Ryzen AI 7 Ryzen AI 400 Series 445" */
    static final Pattern RYZEN = Pattern.compile(
            "\\bRyzen\\s?(AI\\s?)?([3579])\\b(?:\\s?(AI)\\b)?(?:\\s?PRO\\b)?(?:\\s?(HX)\\b)?(?:[,-]?\\s?(?:Ryzen\\sAI\\s\\d00\\sSeries\\s)?(\\d{3,4}[A-Z]{0,2})\\b)?",
            Pattern.CASE_INSENSITIVE);
    /** "Ryzen AI MAX PRO 390", "Ryzen AI Max+ PRO 395" */
    static final Pattern RYZEN_AI_MAX = Pattern.compile("\\bRyzen\\s?AI\\s?Max(\\+)?\\s?(?:PRO\\s)?(\\d{3})\\b", Pattern.CASE_INSENSITIVE);
    /** Short form used by some sellers: "AMD R5 7535U" */
    static final Pattern RYZEN_SHORT = Pattern.compile("\\bR([3579])\\s(\\d{4}[A-Z]{1,2})\\b");
    static final Pattern APPLE = Pattern.compile("\\bM([1-5])(?:\\s?(Pro|Max))?\\b", Pattern.CASE_INSENSITIVE);
    static final Pattern SNAPDRAGON = Pattern.compile("\\bSnapdragon\\s?(X\\d?)\\s?(Elite|Plus)\\b", Pattern.CASE_INSENSITIVE);
    /** "Celeron N4500", "Pentium Silver N6000", "Intel N150", "MediaTek Kompanio 520", "MediaTek MT8183", "AMD A4-9120C" */
    static final Pattern LOW_END = Pattern.compile(
            "\\b(Celeron|Pentium(?:\\sSilver|\\sGold)?|Athlon(?:\\sSilver|\\sGold)?)(?:\\s(N?\\d{4}[A-Z]?))?\\b|\\b(N\\d{3,4})\\b"
            + "|\\bMediaTek\\s(Kompanio\\s\\d{3,4}|MT\\d{4}\\w*)"
            + "|\\b(A\\d{1,2}-\\d{4}[A-Z]?)\\b", Pattern.CASE_INSENSITIVE);
    static final Pattern TOUCH = Pattern.compile("\\b(touch|touchscreen|2-in-1|x360|flip)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern RAM_WORD_AFTER = Pattern.compile("\\s?(?:RAM|(?:LP)?DDR\\d|memory)\\b", Pattern.CASE_INSENSITIVE);
    private static final Set<Integer> RAM_SIZES = Set.of(2, 3, 4, 6, 8, 12, 16, 18, 24, 32, 36, 48, 64, 96, 128);

    /** Fills spec columns from {@code text}; returns which spec groups were found. Existing values are kept. */
    public static Set<Found> extract(Laptop l, String text) {
        Set<Found> found = EnumSet.noneOf(Found.class);
        if (text == null) return found;
        String t = text.replace('\u00A0', ' ').replaceAll("[®™©]", "");

        if (l.getBrand() == null) l.setBrand(brand(t));
        if (l.getBrand() != null) found.add(Found.BRAND);
        if (l.getSeries() == null) l.setSeries(series(t));
        if (l.getSeries() != null) found.add(Found.SERIES);
        if (cpu(l, t)) found.add(Found.CPU);

        // storage first, so its number is not taken as RAM
        Matcher sm = STORAGE.matcher(t);
        int storageStart = -1;
        while (sm.find()) {
            double v = Double.parseDouble(sm.group(1));
            String unit = sm.group(2).toUpperCase(Locale.ROOT);
            int gb = (int) (unit.startsWith("T") ? v * 1024 : v);
            boolean typed = sm.group(3) != null;
            // "128GB RAM" / "32GB DDR5" is memory, not storage
            if (!typed && RAM_WORD_AFTER.matcher(t.substring(sm.end())).lookingAt()) continue;
            if ((typed && gb >= 32) || (!typed && gb >= 128)) {
                l.setStorageGb(gb);
                l.setStorageType(sm.group(3) == null ? "SSD" : normaliseStorage(sm.group(3)));
                storageStart = sm.start();
                found.add(Found.STORAGE);
                break;
            }
        }
        Matcher rm = RAM.matcher(t);
        while (rm.find()) {
            if (rm.start() == storageStart) continue;
            int gb = Integer.parseInt(rm.group(1));
            if (RAM_SIZES.contains(gb)) { l.setRamGb(gb); found.add(Found.RAM); break; }
        }
        Matcher sc = SCREEN.matcher(t);
        if (sc.find()) { l.setScreenIn(new BigDecimal(sc.group(1))); found.add(Found.SCREEN); }

        String gpu = PatternFinder.findFirst(SpecPattern.GPU, t);
        if (gpu != null) {
            l.setGpuModel(gpu);
            l.setGpuType(gpu.toUpperCase(Locale.ROOT).matches(".*(RTX|GTX|RX\\s?\\d).*") ? "Dedicated" : "Integrated");
            found.add(Found.GPU);
        }
        String res = PatternFinder.findFirst(SpecPattern.RESOLUTION, t);
        if (res != null) { l.setResolution(res.toUpperCase(Locale.ROOT)); found.add(Found.RESOLUTION); }
        String os = PatternFinder.findFirst(SpecPattern.OPERATING_SYSTEM, t);
        if (os != null) { l.setOs(normaliseOs(os)); found.add(Found.OS); }
        if (l.getTouchscreen() == null) l.setTouchscreen(TOUCH.matcher(t).find());

        if (l.getCondition() == null) {
            String lower = t.toLowerCase(Locale.ROOT);
            l.setCondition(lower.contains("refurb") ? "Refurbished" : lower.contains("open box") ? "Open Box" : "New");
        }
        return found;
    }

    static final Pattern LAPTOP_WORD = Pattern.compile("\\b(laptop|notebook|macbook|chromebook|googlebook|ultrabook|2-in-1)", Pattern.CASE_INSENSITIVE);
    static final Pattern ACCESSORY_WORD = Pattern.compile(
            "\\b(backpack|bag|sleeve|case|charger|adapter|dock|docking|stand|cooling pad|skin|keyboard cover|screen protector|battery|replacement|lock)\\b",
            Pattern.CASE_INSENSITIVE);

    /**
     * A laptop if a processor, RAM + storage or a known series was found - or a known brand plus a word like
     * "Laptop"/"Notebook". Titles with an accessory word (battery, charger, backpack...) need real hardware specs.
     */
    public static boolean looksLikeLaptop(Laptop l) {
        String t = l.getTitle() == null ? "" : l.getTitle();
        boolean hardware = l.getCpuFamily() != null || (l.getRamGb() != null && l.getStorageGb() != null);
        // "Replacement Battery for Apple MacBook Pro" names a series but is an accessory
        String head = t.length() > 60 ? t.substring(0, 60) : t;   // accessory listings say so up front
        if (ACCESSORY_WORD.matcher(head).find() && !hardware) return false;
        if (hardware || l.getSeries() != null) return true;
        return l.getBrand() != null && LAPTOP_WORD.matcher(t).find();
    }

    private static boolean cpu(Laptop l, String t) {
        Matcher m;
        if ((m = INTEL_ULTRA.matcher(t)).find()) {
            String num = m.group(2);
            set(l, "Intel", "Core Ultra " + m.group(1), num == null ? "Core Ultra " + m.group(1) : "Core Ultra " + m.group(1) + " " + num.toUpperCase(), Integer.parseInt(m.group(1)));
        } else if ((m = INTEL_GEN.matcher(t)).find()) {
            String fam = m.group(1).toLowerCase(Locale.ROOT);
            set(l, "Intel", "Core " + fam, "Core " + fam + "-" + m.group(2).toUpperCase(), fam.charAt(1) - '0');
        } else if ((m = INTEL.matcher(t)).find()) {
            String fam = m.group(1).toLowerCase(Locale.ROOT);
            set(l, "Intel", "Core " + fam, "Core " + fam + "-" + m.group(2).toUpperCase(), fam.charAt(1) - '0');
        } else if ((m = INTEL_CORE_N.matcher(t)).find()) {
            set(l, "Intel", "Core " + m.group(1), "Core " + m.group(1) + " " + m.group(2).toUpperCase(), Integer.parseInt(m.group(1)));
        } else if ((m = RYZEN_AI_MAX.matcher(t)).find()) {
            String fam = "Ryzen AI Max" + (m.group(1) != null ? "+" : "");
            set(l, "AMD", fam, fam + " " + m.group(2), 9);
        } else if ((m = RYZEN.matcher(t)).find()) {
            boolean ai = m.group(1) != null || m.group(3) != null;
            String fam = "Ryzen " + (ai ? "AI " : "") + m.group(2);
            String model = fam + (m.group(4) != null ? " HX" : "") + (m.group(5) != null ? " " + m.group(5).toUpperCase() : "");
            set(l, "AMD", fam, model, Integer.parseInt(m.group(2)));
        } else if ((m = RYZEN_SHORT.matcher(t)).find()) {
            String fam = "Ryzen " + m.group(1);
            set(l, "AMD", fam, fam + " " + m.group(2), Integer.parseInt(m.group(1)));
        } else if ((m = SNAPDRAGON.matcher(t)).find()) {
            String fam = "Snapdragon " + m.group(1).toUpperCase() + " " + capitalise(m.group(2));
            set(l, "Qualcomm", fam, fam, m.group(2).equalsIgnoreCase("Elite") ? 7 : 5);
        } else if (t.toLowerCase(Locale.ROOT).contains("macbook") && (m = APPLE.matcher(t)).find()) {
            String fam = "Apple M" + m.group(1);
            String variant = m.group(2) == null ? null : capitalise(m.group(2));
            set(l, "Apple", fam, variant == null ? fam : fam + " " + variant, variant == null ? 5 : variant.equals("Pro") ? 7 : 9);
        } else if ((m = LOW_END.matcher(t)).find()) {
            if (m.group(3) != null) {                       // "N150"
                set(l, "Intel", "Intel N-series", "Intel " + m.group(3).toUpperCase(), 2);
            } else if (m.group(5) != null) {                // "AMD A4-9120C"
                set(l, "AMD", "AMD A-Series", m.group(5).toUpperCase(), 1);
            } else if (m.group(4) != null) {                // "MediaTek Kompanio 520" / "MediaTek MT8183"
                String model = m.group(4).replaceAll("(?i)^kompanio", "Kompanio");
                set(l, "MediaTek", model.startsWith("Kompanio") ? "MediaTek Kompanio" : "MediaTek", model, 1);
            } else {                                        // "Celeron N4500", "Pentium Silver N6000", "Athlon Gold 7220U"
                String fam = capitaliseWords(m.group(1));
                set(l, fam.startsWith("Athlon") ? "AMD" : "Intel", fam,
                        m.group(2) == null ? fam : fam + " " + m.group(2).toUpperCase(), 2);
            }
        } else {
            return l.getCpuFamily() != null;
        }
        return true;
    }

    private static void set(Laptop l, String brand, String family, String model, int tier) {
        if (l.getCpuFamily() != null) return;   // keep existing value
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
        if (lower.matches(".*\\b(thinkpad|ideapad|thinkbook|legion)\\b.*")) return "Lenovo";
        if (lower.matches(".*\\b(elitebook|probook|zbook|omen|victus|pavilion|dragonfly)\\b.*")) return "HP";
        if (lower.matches(".*\\b(latitude|inspiron|xps|vostro|precision)\\b.*")) return "Dell";
        return null;
    }

    private static String series(String t) {
        String lower = t.toLowerCase(Locale.ROOT);
        for (String s : SERIES) {
            if (Pattern.compile("\\b" + Pattern.quote(s.toLowerCase(Locale.ROOT)) + "(?![a-z])").matcher(lower).find()) return s;
        }
        return null;
    }

    private static String normaliseStorage(String s) {
        if (s.equalsIgnoreCase("flash")) return "eMMC";   // "32 GB Flash Memory" on Chromebooks is eMMC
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

    private static String capitaliseWords(String s) {
        StringBuilder sb = new StringBuilder();
        for (String w : s.trim().split("\\s+")) sb.append(sb.length() == 0 ? "" : " ").append(capitalise(w));
        return sb.toString();
    }

    private static String capitalise(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.ROOT);
    }
}
