package com.lapx.regex;

import com.lapx.entity.Laptop;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/** Regex pattern finding on real titles from the four sites. */
class SpecExtractorTest {

    private static Laptop extract(String title) {
        Laptop l = new Laptop();
        SpecExtractor.extract(l, title);
        return l;
    }

    @Test
    void canadaComputersTitle() {
        Laptop l = extract("ASUS Vivobook 15 15.6\" Intel i5-13420H 16GB 512GB Win11H");
        assertEquals("ASUS", l.getBrand());
        assertEquals("Vivobook", l.getSeries());
        assertEquals("Core i5-13420H", l.getCpuModel());
        assertEquals(16, l.getRamGb());
        assertEquals(512, l.getStorageGb());
        assertEquals(new BigDecimal("15.6"), l.getScreenIn());
        assertEquals("Windows 11 Home", l.getOs());
    }

    @Test
    void pcCanadaCompactTitle() {
        Laptop l = extract("Bi Dragonflyg2 I7-1185g7 4.8g16gb 512gb Ssd 13.3in W10p");
        assertEquals("Core i7-1185G7", l.getCpuModel());
        assertEquals(16, l.getRamGb());
        assertEquals(512, l.getStorageGb());
        assertEquals("SSD", l.getStorageType());
        assertEquals(new BigDecimal("13.3"), l.getScreenIn());
    }

    @Test
    void shortGigabyteNotation() {
        Laptop l = extract("Lenovo T15 GEN 1 I5-10210U W10 8G 256G");
        assertEquals(8, l.getRamGb());
        assertEquals(256, l.getStorageGb());
        assertEquals("Lenovo", l.getBrand());
        assertEquals("Core i5-10210U", l.getCpuModel());
    }

    @Test
    void gamingAndRefurbished() {
        Laptop l = extract("Refurbished MSI Katana 15 15.6\" Core Ultra 7 155H 32GB RAM 1TB NVMe SSD RTX 4060");
        assertEquals("Core Ultra 7 155H", l.getCpuModel());
        assertEquals(32, l.getRamGb());
        assertEquals(1024, l.getStorageGb());
        assertEquals("Dedicated", l.getGpuType());
        assertEquals("Refurbished", l.getCondition());
    }

    @Test
    void cpuFormatsSeenInTheData() {
        assertEquals("Ryzen AI 9 HX 370", extract("ASUS ROG Zephyrus G14 14\" OLED Ryzen AI9 HX 370 RTX 5080 32GB 1TB").getCpuModel());
        assertEquals("Ryzen AI 7 350", extract("Gigabyte AERO X16 16\" Ryzen 7 AI 350 RTX 5050 16GB 1TB").getCpuModel());
        assertEquals("Ryzen AI 7 445", extract("Lenovo 83S2000AUS 16\" AMD Ryzen AI 7, 445 32GB 1TB").getCpuModel());
        assertEquals("Ryzen AI 7 445", extract("Notebook - AMD Ryzen AI 7 Ryzen AI 400 Series 445 - 16 GB").getCpuModel());
        assertEquals("Ryzen 7 7730U", extract("HP Windows Laptop 15.6\" Touchscreen AMD Ryzen 7-7730U 16GB 512GB").getCpuModel());
        assertEquals("Ryzen 5 7535U", extract("TOPSELLER TP E14 AMD G6 AMD R5 7535U 2.90G 16GB 256GB").getCpuModel());
        assertEquals("Core i7-13620H", extract("ASUS VivoBook 15 - Intel Core i7 - 13620H - 16 GB RAM").getCpuModel());
        assertEquals("Core 5 210H", extract("ASUS TUF F17 17.3\" Intel Core 5-210H GeForce RTX 3050").getCpuModel());
        assertEquals("Celeron N4500", extract("Chromebook - Intel Celeron N4500 - 128GB EMMC - 4GB RAM").getCpuModel());
        assertEquals("Intel N150", extract("15.6' FHD Laptop - Intel N150 Processor - 128 GB UFS").getCpuModel());
        assertEquals("Kompanio 520", extract("Chromebook - MediaTek Kompanio 520 - 64 GB EMMC").getCpuModel());
        assertEquals("Apple M5 Pro", extract("APPLE MacBook Pro 14' M5PRO - Spaceblack").getCpuModel());
        assertEquals("Core i5-4310M", extract("REFURBISHED Dell Latitude E6540 Notebook 15.6\" Core i5 4th Gen 4310M 8GB RAM 480GBSSD").getCpuModel());
        assertEquals(480, extract("REFURBISHED Dell Latitude E6540 Notebook 15.6\" Core i5 4th Gen 4310M 8GB RAM 480GBSSD").getStorageGb());
        assertEquals("Ryzen AI Max+ 395", extract("HP ZBook Ultra G1a 14' - AMD Ryzen AI Max+ PRO 395 - 64 GB").getCpuModel());
        assertEquals("A4-9120C", extract("HP Chromebook 14A G5 - AMD A-Series A4-9120C - 4 GB - 32 GB Flash Memory").getCpuModel());
        assertEquals(32, extract("HP Chromebook 14A G5 - AMD A-Series A4-9120C - 4 GB - 32 GB Flash Memory").getStorageGb());
        Laptop lenovo = extract("V14 G5 IRL 3.60 GHz W11P64 8.0GB 256GB PCIe 14 - Intel® Core™ 5 210H");
        assertEquals(8, lenovo.getRamGb());
        assertEquals("Core 5 210H", lenovo.getCpuModel());
    }

    private static boolean isLaptop(String title) {
        Laptop l = new Laptop();
        l.setTitle(title);
        SpecExtractor.extract(l, title);
        return SpecExtractor.looksLikeLaptop(l);
    }

    @Test
    void accessoryIsNotALaptop() {
        assertFalse(isLaptop("Targus 15.6 inch Laptop Backpack - Black"));
        assertFalse(isLaptop("Dell 130W USB-C Laptop Charger"));
        assertFalse(isLaptop("A1189 Replacement Battery for Apple MacBook Pro 17\" A1151, MB166LL/A | 10.8V 6600mAh"));
        assertTrue(isLaptop("HP EliteBook 840 14\" i7-1365U 16GB 512GB SSD, long battery life"));
        assertTrue(isLaptop("HP Chromebook 14A G5 14' Chromebook - AMD A-Series A4-9120C - 4 GB - 32 GB Flash Memory - English Keyboard - Battery 47.4 Wh"));
        assertTrue(isLaptop("Apple MacBook Air 13 M3 8GB 256GB"));
        assertTrue(isLaptop("Dell Pro 14 Plus PB14250 14\" Clamshell Copilot+ PC Notebook - Full HD"));
        assertTrue(isLaptop("MICROSOFT SURFACE LAPTOP7 15IN U7/32/512 COMM BLG BLK W11P"));
    }
}
