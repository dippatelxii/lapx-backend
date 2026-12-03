package com.lapx.similarity;

/** Cosine similarity and Euclidean distance between feature vectors. */
public final class SimilarityMetrics {

    private SimilarityMetrics() {}

    /** dot(a,b) / (|a| * |b|) -> 1.0 = same direction (same spec "shape"), 0 = nothing in common. */
    public static double cosine(double[] a, double[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na == 0 && nb == 0) return 1;   // both at the minimum of every feature
        if (na == 0 || nb == 0) return 0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    /** sqrt(sum((a_i - b_i)^2)) -> 0 = identical specs. */
    public static double euclidean(double[] a, double[] b) {
        double s = 0;
        for (int i = 0; i < a.length; i++) {
            double d = a[i] - b[i];
            s += d * d;
        }
        return Math.sqrt(s);
    }

    /**
     * Combined score in [0,1]. Cosine alone ignores magnitude (a cheap and an expensive laptop can point
     * the same way), so it is averaged with the Euclidean distance turned into a similarity.
     */
    public static double combined(double[] a, double[] b, double maxDistance) {
        double distanceSimilarity = 1 - Math.min(1, euclidean(a, b) / maxDistance);
        return 0.5 * cosine(a, b) + 0.5 * distanceSimilarity;
    }
}
