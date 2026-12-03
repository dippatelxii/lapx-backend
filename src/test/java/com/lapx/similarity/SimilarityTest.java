package com.lapx.similarity;

import com.lapx.entity.Laptop;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimilarityTest {

    private static Laptop laptop(long id, int price, int ram, int storage, double screen, int tier) {
        return Laptop.builder().id(id).priceCad(BigDecimal.valueOf(price)).ramGb(ram).storageGb(storage)
                .screenIn(BigDecimal.valueOf(screen)).cpuTier(tier).storageType("SSD").gpuType("Integrated")
                .touchscreen(false).build();
    }

    @Test
    void metrics() {
        assertEquals(1.0, SimilarityMetrics.cosine(new double[]{1, 2}, new double[]{2, 4}), 1e-9);
        assertEquals(0.0, SimilarityMetrics.cosine(new double[]{1, 0}, new double[]{0, 1}), 1e-9);
        assertEquals(5.0, SimilarityMetrics.euclidean(new double[]{0, 0}, new double[]{3, 4}), 1e-9);
    }

    @Test
    void similarSpecsScoreHigherThanDifferentSpecs() {
        Laptop target = laptop(1, 900, 16, 512, 15.6, 5);
        Laptop close = laptop(2, 950, 16, 512, 15.6, 5);
        Laptop far = laptop(3, 3500, 64, 2048, 18, 9);
        FeatureExtractor fx = new FeatureExtractor();
        fx.fit(List.of(target, close, far));
        double[] t = fx.extract(target).values();
        double max = FeatureExtractor.maxDistance();
        assertTrue(SimilarityMetrics.combined(t, fx.extract(close).values(), max)
                > SimilarityMetrics.combined(t, fx.extract(far).values(), max));
    }
}
