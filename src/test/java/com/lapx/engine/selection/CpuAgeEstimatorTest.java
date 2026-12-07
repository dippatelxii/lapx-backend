package com.lapx.engine.selection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CpuAgeEstimatorTest {

    @Test
    void readsProcessorGenerations() {
        assertEquals(2017, CpuAgeEstimator.estimateYear("Core i7-8650U", null));
        assertEquals(2019, CpuAgeEstimator.estimateYear("Core i5-10210U", null));
        assertEquals(2023, CpuAgeEstimator.estimateYear("Core i5-1334U", null));
        assertEquals(2011, CpuAgeEstimator.estimateYear("Core i7", "HP EliteBook 8460p Intel 2nd Gen Core i7 2.70 GHz"));
        assertEquals(2024, CpuAgeEstimator.estimateYear("Core Ultra 5 226V", null));
        assertEquals(2024, CpuAgeEstimator.estimateYear("Core 5 320", null));
        assertEquals(2023, CpuAgeEstimator.estimateYear("Ryzen 7 7735HS", null));
        assertEquals(2023, CpuAgeEstimator.estimateYear(null, "ASUS Vivobook Go 14 Intel N100 4GB"));
        assertEquals(2020, CpuAgeEstimator.estimateYear(null, "Acer Chromebook 315 Intel N4500 4GB"));
        assertEquals(2022, CpuAgeEstimator.estimateYear(null, "Apple MacBook Air M2 8GB 256GB"));
        assertNull(CpuAgeEstimator.estimateYear(null, "Mystery laptop 8GB"));
    }
}
