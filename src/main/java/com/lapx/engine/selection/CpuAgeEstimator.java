package com.lapx.engine.selection;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Estimates the year a laptop's processor came out, from its model name or title, with regular
 * expressions (Chapter 8). Used by the value score so a 2011 Core i7 does not count the same as a 2024 one.
 * Returns null when nothing recognisable is found.
 */
public final class CpuAgeEstimator {

    private CpuAgeEstimator() {}

    private static final Pattern CORE_ULTRA = Pattern.compile("core\\s*ultra|core\\s*[3579]\\s+\\d{3}");
    private static final Pattern INTEL_CORE = Pattern.compile("i[3579][\\s-]*(\\d{4,5})");
    private static final Pattern GEN_IN_TITLE = Pattern.compile("(\\d{1,2})(?:st|nd|rd|th)\\s*gen");
    private static final Pattern RYZEN = Pattern.compile("ryzen\\s*(?:ai\\b|[3579]\\s*(?:pro\\s*)?(\\d)\\d{3})");
    private static final Pattern APPLE_M = Pattern.compile("\\bm([1-4])\\b");
    private static final Pattern INTEL_N_NEW = Pattern.compile("\\bn(?:50|97|100|150|200|250|300|305|355)\\b");
    private static final Pattern INTEL_N_OLD = Pattern.compile("\\bn[3-6]\\d{3}\\b");

    /** Intel Core generation -> launch year (approximate). */
    private static int intelGenYear(int gen) {
        return switch (gen) {
            case 1 -> 2010; case 2 -> 2011; case 3 -> 2012; case 4 -> 2013; case 5, 6 -> 2015;
            case 7 -> 2016; case 8 -> 2017; case 9 -> 2018; case 10 -> 2019; case 11 -> 2020;
            case 12 -> 2022; case 13 -> 2023; default -> gen > 13 ? 2024 : 2010;
        };
    }

    public static Integer estimateYear(String cpuModel, String title) {
        String text = ((cpuModel == null ? "" : cpuModel) + " " + (title == null ? "" : title)).toLowerCase();

        if (CORE_ULTRA.matcher(text).find()) return 2024;

        Matcher m = INTEL_CORE.matcher(text);
        if (m.find()) {
            String digits = m.group(1);
            // i7-8650U -> 8th gen; i5-1334U and i7-13700H -> 13th gen (10th gen onwards starts with "1")
            int gen = digits.charAt(0) == '1' ? Integer.parseInt(digits.substring(0, 2)) : digits.charAt(0) - '0';
            return intelGenYear(gen);
        }
        m = GEN_IN_TITLE.matcher(text);
        if (m.find() && text.contains("core")) return intelGenYear(Integer.parseInt(m.group(1)));

        m = RYZEN.matcher(text);
        if (m.find()) {
            if (m.group(1) == null) return 2024;                 // Ryzen AI
            int series = Integer.parseInt(m.group(1));           // Ryzen 7 7735HS -> 7
            return Math.min(2024, 2016 + series);                // 3000 -> 2019 ... 8000 -> 2024
        }
        m = APPLE_M.matcher(text);
        if (m.find() && (text.contains("apple") || text.contains("macbook"))) {
            return new int[]{0, 2020, 2022, 2023, 2024}[Integer.parseInt(m.group(1))];
        }
        if (INTEL_N_NEW.matcher(text).find()) return 2023;       // N100 / N150 / N200 family
        if (INTEL_N_OLD.matcher(text).find()) return 2020;       // N4500, N5030, ...
        return null;
    }
}
