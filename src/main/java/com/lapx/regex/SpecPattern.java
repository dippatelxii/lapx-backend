package com.lapx.regex;

import java.util.regex.Pattern;

/** Named regex patterns for pulling laptop specs and other data out of free text (titles, crawled pages). */
public enum SpecPattern {
    /** "16GB", "16 GB DDR5", "32GB RAM" - 1-2 digit or 128 GB not followed by a storage word. */
    RAM("\\b(?:\\d{1,2}|128)\\s?GB\\b(?!\\s?(?:SSD|HDD|eMMC|NVMe|PCIe|UFS|storage|flash))(?:\\s?(?:LP)?DDR\\d[Xx]?)?",
            Pattern.CASE_INSENSITIVE),
    /** "512GB SSD", "1TB NVMe SSD", "128 GB eMMC" */
    STORAGE("\\b\\d+(?:\\.\\d+)?\\s?(?:GB|TB)\\s?(?:(?:PCIe|NVMe|M\\.2)\\s?)*(?:SSD|HDD|eMMC|UFS)\\b", Pattern.CASE_INSENSITIVE),
    /** "i7-13700H", "Core i5 1335U", "Core Ultra 7 155H", "Core 5 120U" */
    INTEL_CPU("\\b(?:Core\\s?)?(?:i[3579]|Ultra\\s?[579]|(?<=Core\\s)[357])[-\\s]?\\d{3,5}[A-Z]{0,2}\\b", Pattern.CASE_INSENSITIVE),
    /** "Ryzen 7 7735HS", "Ryzen AI 9 HX 370" */
    AMD_CPU("\\bRyzen\\s?(?:AI\\s)?[3579](?:\\s?PRO)?(?:\\s?HX)?\\s?\\d{3,4}[A-Z]{0,2}\\b", Pattern.CASE_INSENSITIVE),
    /** "Apple M3 Pro", "Snapdragon X Elite" */
    OTHER_CPU("\\b(?:Apple\\s)?M[1-5](?:\\s(?:Pro|Max))?\\b(?=.*\\b(?:Apple|MacBook)\\b)|\\bSnapdragon\\s?X\\d?\\s?(?:Elite|Plus)\\b",
            Pattern.CASE_INSENSITIVE),
    /** 15.6", 14'', 16-inch, 13.3 in */
    SCREEN_SIZE("\\b1[0-8](?:\\.\\d)?\\s?(?:\"|''|”|-?\\s?inch(?:es)?\\b|in\\b)", Pattern.CASE_INSENSITIVE),
    RESOLUTION("\\b(?:\\d{4}\\s?x\\s?\\d{3,4}|FHD\\+?|WUXGA|QHD\\+?|WQXGA|2\\.5K|2\\.8K|3K|4K|UHD|OLED)\\b", Pattern.CASE_INSENSITIVE),
    GPU("\\b(?:(?:GeForce\\s)?RTX\\s?\\d{4}(?:\\s?Ti)?|GTX\\s?\\d{4}(?:\\s?Ti)?|Radeon\\s?(?:RX\\s?)?\\w+|Intel\\s(?:Arc|Iris\\sXe)(?:\\s\\w+)?)",
            Pattern.CASE_INSENSITIVE),
    PRICE("(?:C?\\$|CAD\\s?)\\s?\\d{1,3}(?:,\\d{3})*(?:\\.\\d{2})?", Pattern.CASE_INSENSITIVE),
    OPERATING_SYSTEM("\\b(?:Windows\\s?1[01](?:\\s?(?:Home|Pro|S))?|Win1[01]\\s?[HP]?|Chrome\\s?OS|macOS)\\b", Pattern.CASE_INSENSITIVE),
    URL("https?://[\\w.-]+(?:/[\\w\\-./?%&=+#:~]*)?", 0),
    EMAIL("\\b[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+\\b", 0),
    PHONE("(?:\\+?1[-.\\s]?)?\\(?\\b\\d{3}\\)?[-.\\s]\\d{3}[-.\\s]\\d{4}\\b", 0);

    private final Pattern pattern;

    SpecPattern(String regex, int flags) {
        this.pattern = Pattern.compile(regex, flags);
    }

    public Pattern pattern() { return pattern; }
}
