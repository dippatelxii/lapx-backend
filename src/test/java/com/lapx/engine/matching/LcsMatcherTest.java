package com.lapx.engine.matching;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LcsMatcherTest {

    private static List<String> w(String s) {
        return s.isEmpty() ? List.of() : Arrays.asList(s.split(" "));
    }

    @Test
    void textbookLcsLength() {
        // Classic example: LCS of ABCBDAB and BDCABA has length 4
        List<String> a = Arrays.asList("A,B,C,B,D,A,B".split(","));
        List<String> b = Arrays.asList("B,D,C,A,B,A".split(","));
        assertEquals(4, LcsMatcher.lcs(a, b).size());
        assertEquals(4, LcsMatcher.table(a, b)[a.size()][b.size()]);
    }

    @Test
    void sameLaptopDifferentRetailersScoresHigh() {
        LcsMatcher.Result r = LcsMatcher.compare(
                w("asus vivobook go 15.6 fhd intel n150 4gb 128gb windows 11"),
                w("asus vivobook go 15 n150 4gb 128gb windows 11 silver"));
        assertEquals(List.of("asus", "vivobook", "go", "n150", "4gb", "128gb", "windows", "11"), r.commonWords());
        assertTrue(r.score() >= 0.7);
    }

    @Test
    void differentLaptopsScoreLow() {
        LcsMatcher.Result r = LcsMatcher.compare(
                w("asus vivobook go 15.6 intel n150 4gb 128gb"),
                w("asus rog strix g16 intel core i9 32gb 1tb rtx 4070"));
        assertTrue(r.score() < 0.4);
    }

    @Test
    void identicalAndEmpty() {
        assertEquals(1.0, LcsMatcher.compare(w("hp 15 i5 16gb"), w("hp 15 i5 16gb")).score());
        assertEquals(0.0, LcsMatcher.compare(w(""), w("hp 15")).score());
    }
}
