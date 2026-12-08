package com.lapx.pipeline;

import com.lapx.entity.Laptop;
import com.lapx.regex.SpecExtractor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductMatcherTest {

    private static Laptop laptop(String site, String id, String title, String url) {
        Laptop l = Laptop.builder().sourceSite(site).sourceProductId(id).title(title).productUrl(url)
                .priceCad(new BigDecimal("999")).build();
        SpecExtractor.extract(l, title);
        return l;
    }

    @Test
    void partNumbersAreNormalisedAcrossRegions() {
        assertEquals("21sx0039", ProductMatcher.partNumber("21SX0039US"));
        assertEquals("21sx0039", ProductMatcher.partNumber("21SX0039CA"));
        assertEquals("c0dp9ut", ProductMatcher.partNumber("C0DP9UT#ABA"));
        assertEquals("c0dp9ut", ProductMatcher.partNumber("C0DP9UT/ABL"));
        assertEquals("apple:mdhh4", ProductMatcher.partNumber("MDHH4LL/A"));
        assertEquals("x1502vads51", ProductMatcher.partNumber("X1502VA-DS51-CA"));
        assertEquals("nhqzaaa003", ProductMatcher.partNumber("NH.QZAAA.003"));
    }

    @Test
    void specsAndProductLinesAreNotPartNumbers() {
        for (String w : List.of("i7-13620H", "13620H", "16GB", "512GB", "RTX5060", "2560x1600", "Win11H", "WUXGA",
                "PC14250", "Area-51", "Gen5", "DDR5", "Zenbook", "A12-9800B")) {
            assertNull(ProductMatcher.partNumber(w), w);
        }
    }

    @Test
    void groupsTheSameLaptopFromPartNumbersInIdTitleAndUrl() {
        Laptop pc = laptop("PC Canada", "21QT0029US",
                "Lenovo ThinkPad P14s Gen 6 21QT0029US 14.5' Mobile Workstation - Intel Core Ultra 7 265H - 32 GB - 1 TB SSD",
                "https://www.pc-canada.com/item/21qt0029us");
        Laptop ne = laptop("Newegg", "9SIA1", "Lenovo ThinkPad P14s Gen 6 21QT0029CA 14.5\" Intel Core Ultra 7 265H, 32GB, 1TB SSD",
                "https://www.newegg.ca/p/1");
        Laptop hg = laptop("HomeGadgets", null, "LENOVO ThinkPad P14s Gen 6 14.5' Mobile Workstation",   // no specs in title
                "https://www.homegadgets.ca/laptops/lenovo-21qt0029us-thinkpad-p14s-gen-6-14-5");
        Laptop cc = laptop("Canada Computers", null, "ASUS Vivobook 15 15.6\" Intel i5-13420H 16GB 512GB Win11H",
                "https://www.canadacomputers.com/en/windows-laptops/274437/asus-vivobook-15-15-6-intel-i5-13420h-16gb-512gb-win11h-x1502va-ds51-ca.html");

        assertEquals(1, ProductMatcher.assignGroups(List.of(pc, ne, hg, cc)));
        assertEquals(pc.getGroupId(), ne.getGroupId());
        assertEquals(pc.getGroupId(), hg.getGroupId());
        assertNotEquals(pc.getGroupId(), cc.getGroupId());
    }

    @Test
    void neverGroupsDifferentConfigurations() {
        // same spec key except the GPU
        Laptop a = laptop("Canada Computers", null, "Acer Predator Helios Neo 16\" Ultra 9-275HX RTX 5060 32GB 1TB Win11H", "https://cc/a");
        Laptop b = laptop("HomeGadgets", null, "ACER Predator Helios Neo 16' Ultra 9-275HX RTX 5070 32GB 1TB Win11H", "https://hg/b");
        // a family code shared by two different RAM sizes is ignored
        Laptop c = laptop("Newegg", "1", "Dell Pro 14 P714250X 14\" Intel Core Ultra 5 16GB 512GB", "https://ne/c");
        Laptop d = laptop("PC Canada", "X", "Dell Pro 14 P714250X 14' Intel Core Ultra 5 - 32 GB - 512 GB SSD", "https://pc/d");

        assertEquals(0, ProductMatcher.assignGroups(List.of(a, b, c, d)));
        assertNotEquals(a.getGroupId(), b.getGroupId());
        assertNotEquals(c.getGroupId(), d.getGroupId());
    }

    @Test
    void differentModelLinesInTheSameSeriesAreDifferentLaptops() {
        Laptop e16 = laptop("Canada Computers", null, "Lenovo ThinkPad E16 Gen 3 16\" Intel Ultra 7-255H 16GB 512GB Win11P", "https://cc/e16");
        Laptop p16s = laptop("PC Canada", "X1", "Lenovo ThinkPad P16s Gen 4 16' Mobile Workstation - Intel Core Ultra 7 255H - 16 GB - 512 GB SSD", "https://pc/p16s");
        Laptop p16s2 = laptop("Newegg", "X2", "Lenovo ThinkPad P16s Gen 4 16\" Mobile Workstation - Intel Core Ultra 7 255H - 16 GB - 512 GB SSD", "https://ne/p16s");
        assertEquals("e16", ProductMatcher.modelLine(e16));
        assertEquals(1, ProductMatcher.assignGroups(List.of(e16, p16s, p16s2)));
        assertNotEquals(e16.getGroupId(), p16s.getGroupId());
        assertEquals(p16s.getGroupId(), p16s2.getGroupId());
    }

    @Test
    void specWordsInUrlsAreNotPartNumbers() {
        Laptop t14 = laptop("Canada Computers", null, "LENOVO NB TP T14 AMD G6 AI_R7 32G 512G 11P",
                "https://www.canadacomputers.com/en/business-laptops/274908/lenovo-nb-tp-t14-amd-g6-ai-r7-32g-512g-11p-21qj00ctus.html");
        Laptop t16 = laptop("Canada Computers", null, "LENOVO NB TP T16 AMD G4 AI_R7 32G 512G 11P",
                "https://www.canadacomputers.com/en/business-laptops/274618/lenovo-nb-tp-t16-amd-g4-ai-r7-32g-512g-11p-21qn0046us.html");
        assertTrue(ProductMatcher.partNumbers(t14).contains("21qj00ct"));
        ProductMatcher.assignGroups(List.of(t14, t16));
        assertNotEquals(t14.getGroupId(), t16.getGroupId());
    }
}
