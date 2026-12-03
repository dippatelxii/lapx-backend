package com.lapx.regex;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PatternFinderTest {

    private static final String TITLE =
            "ASUS Vivobook 15 15.6\" Intel i5-13420H 16GB 512GB SSD Win11H RTX 4050 - $1,299.99 call 519-555-0199";

    @Test
    void findsSpecsInTitle() {
        assertEquals(List.of("16GB"), PatternFinder.findAll(SpecPattern.RAM, TITLE));
        assertEquals(List.of("512GB SSD"), PatternFinder.findAll(SpecPattern.STORAGE, TITLE));
        assertEquals(List.of("i5-13420H"), PatternFinder.findAll(SpecPattern.INTEL_CPU, TITLE));
        assertEquals(List.of("15.6\""), PatternFinder.findAll(SpecPattern.SCREEN_SIZE, TITLE));
        assertEquals(List.of("$1,299.99"), PatternFinder.findAll(SpecPattern.PRICE, TITLE));
        assertEquals(List.of("RTX 4050"), PatternFinder.findAll(SpecPattern.GPU, TITLE));
        assertEquals(List.of("519-555-0199"), PatternFinder.findAll(SpecPattern.PHONE, TITLE));
    }

    @Test
    void findsAmdAndIntelUltra() {
        assertEquals(List.of("Ryzen 7 7735HS"), PatternFinder.findAll(SpecPattern.AMD_CPU, "Lenovo Ryzen 7 7735HS 16GB"));
        assertFalse(PatternFinder.findAll(SpecPattern.INTEL_CPU, "Core Ultra 7 155H").isEmpty());
    }

    @Test
    void findAllPatternsOnlyReturnsMatches() {
        var result = PatternFinder.findAllPatterns("Contact sales@example.com");
        assertEquals(List.of(SpecPattern.EMAIL), List.copyOf(result.keySet()));
    }
}
