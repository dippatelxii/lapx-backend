package com.lapx.similarity;

import com.lapx.entity.Laptop;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Step 1 of similarity detection: turn laptop specs into comparable feature vectors.
 * {@link #fit} learns min / max / mean per feature over all laptops; {@link #extract} then scales each
 * value to [0,1], fills a missing value with that feature's mean, and multiplies by the feature weight.
 */
public class FeatureExtractor {

    public static final String[] NAMES = {"price", "ram", "storage", "screen", "cpuTier", "ssd", "dedicatedGpu", "touchscreen"};
    /** How much each feature matters when comparing two laptops. */
    public static final double[] WEIGHTS = {1.0, 1.0, 0.9, 0.7, 1.0, 0.4, 0.8, 0.3};

    private static final List<Function<Laptop, Double>> RAW = List.of(
            // log scale: prices span $199-$23,000, so a $50 gap must still register on a $900 laptop
            l -> l.getPriceCad() == null || l.getPriceCad().signum() <= 0 ? null : Math.log(l.getPriceCad().doubleValue()),
            l -> log2(l.getRamGb()),
            l -> log2(l.getStorageGb()),
            l -> l.getScreenIn() == null ? null : l.getScreenIn().doubleValue(),
            l -> l.getCpuTier() == null ? null : l.getCpuTier().doubleValue(),
            l -> l.getStorageType() == null ? null : l.getStorageType().toUpperCase(Locale.ROOT).contains("SSD") ? 1.0 : 0.0,
            l -> l.getGpuType() == null ? null : "dedicated".equalsIgnoreCase(l.getGpuType()) ? 1.0 : 0.0,
            l -> l.getTouchscreen() == null ? null : l.getTouchscreen() ? 1.0 : 0.0);

    private final double[] min = new double[RAW.size()];
    private final double[] max = new double[RAW.size()];
    private final double[] mean = new double[RAW.size()];

    public void fit(List<Laptop> all) {
        for (int f = 0; f < RAW.size(); f++) {
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE, sum = 0;
            int n = 0;
            for (Laptop l : all) {
                Double v = RAW.get(f).apply(l);
                if (v == null) continue;
                lo = Math.min(lo, v);
                hi = Math.max(hi, v);
                sum += v;
                n++;
            }
            min[f] = n == 0 ? 0 : lo;
            max[f] = n == 0 ? 1 : hi;
            mean[f] = n == 0 ? 0 : sum / n;
        }
    }

    public FeatureVector extract(Laptop laptop) {
        double[] v = new double[RAW.size()];
        for (int f = 0; f < RAW.size(); f++) {
            Double raw = RAW.get(f).apply(laptop);
            double x = raw == null ? mean[f] : raw;
            double range = max[f] - min[f];
            double scaled = range == 0 ? 0 : (x - min[f]) / range;
            v[f] = Math.max(0, Math.min(1, scaled)) * WEIGHTS[f];
        }
        return new FeatureVector(laptop.getId(), v);
    }

    /** Largest possible Euclidean distance between two vectors (every feature at opposite ends). */
    public static double maxDistance() {
        double s = 0;
        for (double w : WEIGHTS) s += w * w;
        return Math.sqrt(s);
    }

    private static Double log2(Integer gb) {
        return gb == null || gb <= 0 ? null : Math.log(gb) / Math.log(2);
    }
}
