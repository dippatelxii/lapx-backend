package com.lapx.pipeline;

import com.lapx.regex.DataValidator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class RowValidatorTest {

    private static RawRow row(String title, String price, String url, String shipping) {
        return new RawRow("test.csv", 2, DataValidator.siteOf(url), null, null, title, price, shipping, url, LocalDate.of(2026, 11, 25));
    }

    private static final String NE = "https://www.newegg.ca/lenovo-ideapad-15-3/p/N82E16834840835";
    private static final String HG = "https://www.homegadgets.ca/laptops/lenovo-thinkbook-14-touchscreen";

    @Test
    void acceptsAndCleans() {
        var r = RowValidator.validate(row("  Lenovo IdeaPad 15.3\"  Intel Core 5 320 16GB ", "849.99", NE + "?Item=1#x", "$16.39 Shipping"));
        assertTrue(r.valid());
        assertEquals("Newegg", r.row().site());
        assertEquals(new BigDecimal("849.99"), r.row().price());
        assertEquals(new BigDecimal("16.39"), r.row().shipping());
        assertEquals(NE, r.row().url());
        assertEquals("Lenovo IdeaPad 15.3\" Intel Core 5 320 16GB", r.row().title());
    }

    @Test
    void homeGadgetsPriceComesFromTitle() {
        var r = RowValidator.validate(row(
                "LENOVO ThinkBook 14' Touchscreen Business Laptop - (Intel Core 7 240H/16 GB RAM/512 GB SSD) - Grey Laptop from $1,860.95 Compare 6 retailers At its 30-day low",
                "$3489.99", HG, null));
        assertTrue(r.valid());
        assertEquals(new BigDecimal("1860.95"), r.row().price());     // not the wrong $3489.99 column
        assertEquals("LENOVO ThinkBook 14' Touchscreen Business Laptop - (Intel Core 7 240H/16 GB RAM/512 GB SSD) - Grey", r.row().title());
        assertEquals("no price in HomeGadgets title",
                RowValidator.validate(row("HP Pavilion 15 Laptop i5 16GB 512GB", "$999", HG, null)).rejectReason());
    }

    @Test
    void rejectsBadRows() {
        assertEquals("missing product URL", RowValidator.validate(row("2026-11-04T18:40:51|laptop", null, null, null)).rejectReason());
        assertEquals("URL is not from one of the 4 retailers",
                RowValidator.validate(row("Lenovo ThinkPad E14 i5 16GB", "899", "https://www.amazon.ca/dp/B0X", null)).rejectReason());
        assertEquals("URL is not a Newegg product page",
                RowValidator.validate(row("Lenovo ThinkPad E14 i5 16GB", "899", "https://www.newegg.ca/Laptops/SubCategory/ID-32", null)).rejectReason());
        assertEquals("missing price", RowValidator.validate(row("Lenovo ThinkPad E14 i5 16GB", "", NE, null)).rejectReason());
        assertEquals("price out of range ($50-$60,000)", RowValidator.validate(row("Lenovo ThinkPad E14 i5 16GB", "9.99", NE, null)).rejectReason());
        assertEquals("invalid title", RowValidator.validate(row("Lenovo {Product Condition Short}", "899", NE, null)).rejectReason());
    }

    @Test
    void shipping() {
        assertEquals(BigDecimal.ZERO, RowValidator.shipping("Free Shipping"));
        assertEquals(new BigDecimal("4.99"), RowValidator.shipping("$4.99 Shipping"));
        assertNull(RowValidator.shipping(null));
    }
}
