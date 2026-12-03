package com.lapx.crawler;

import com.lapx.crawler.parser.CanadaComputersParser;
import com.lapx.crawler.parser.HomeGadgetsParser;
import com.lapx.entity.Laptop;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CrawlerParsingTest {

    @Test
    void robotsTxtLongestMatchWins() {
        RobotsTxt r = RobotsTxt.parse("""
                User-agent: ClaudeBot
                Disallow: /

                User-agent: *
                Disallow: /*?order=
                Disallow: /cart
                Allow: /cart/public
                Crawl-delay: 2
                """, "LapXBot");
        assertTrue(r.isAllowed("/en/98/windows-laptops"));
        assertFalse(r.isAllowed("/en/98/windows-laptops?order=price"));
        assertFalse(r.isAllowed("/cart/items"));
        assertTrue(r.isAllowed("/cart/public/x"));
        assertEquals(2000, r.crawlDelayMs());
        assertFalse(RobotsTxt.parse("User-agent: LapXBot\nDisallow: /\n", "LapXBot").isAllowed("/x"));
    }

    @Test
    void htmlParserExtractsTextAndAbsoluteLinks() {
        var doc = Jsoup.parse("<html><body><script>var x=1</script><p>Hello <b>laptops</b></p>"
                + "<a href='/en/1/a.html#top'>a</a> <a href='mailto:x@y.z'>m</a></body></html>", "https://shop.example/");
        HtmlParser p = new HtmlParser();
        assertEquals("Hello laptops a m", p.extractText(doc));
        assertEquals(Set.of("https://shop.example/en/1/a.html"), p.extractLinks(doc));
    }

    @Test
    void canadaComputersProductFromJsonLd() {
        String url = "https://www.canadacomputers.com/en/windows-laptops/274437/asus-vivobook-15-x1502va-ds51-ca.html";
        String html = """
                <html><head><title>x</title>
                <script type="application/ld+json">{"@context":"https://schema.org/","@type":"Product",
                  "name":"ASUS Vivobook 15 15.6&quot; Intel i5-13420H 16GB 512GB Win11H","mpn":"X1502VA-DS51-CA",
                  "brand":{"@type":"Brand","name":"ASUS"},
                  "offers":{"@type":"Offer","price":799.88,"priceCurrency":"CAD","itemCondition":"https://schema.org/NewCondition"}}
                </script></head><body></body></html>""";
        CanadaComputersParser parser = new CanadaComputersParser();
        assertTrue(parser.isProductPage(url + "?utm=1"));
        assertTrue(parser.shouldFollow("https://www.canadacomputers.com/en/98/windows-laptops?page=2"));
        assertFalse(parser.shouldFollow("https://www.canadacomputers.com/qc/98/windows-laptops"));

        Laptop l = parser.parseProduct(url, Jsoup.parse(html, url)).orElseThrow();
        assertEquals("ASUS Vivobook 15 15.6\" Intel i5-13420H 16GB 512GB Win11H", l.getTitle());
        assertEquals(new BigDecimal("799.88"), l.getPriceCad());
        assertEquals("274437", l.getSourceProductId());
        assertEquals("ASUS", l.getBrand());
        assertEquals("Vivobook", l.getSeries());
        assertEquals("Core i5", l.getCpuFamily());
        assertEquals("Core i5-13420H", l.getCpuModel());
        assertEquals(16, l.getRamGb());
        assertEquals(512, l.getStorageGb());
        assertEquals(new BigDecimal("15.6"), l.getScreenIn());
        assertEquals("Windows 11 Home", l.getOs());
        assertEquals("New", l.getCondition());
    }

    @Test
    void homeGadgetsAggregateOfferAndNonLaptopRejected() {
        HomeGadgetsParser parser = new HomeGadgetsParser();
        String url = "https://www.homegadgets.ca/laptops/asus-l1404ga-ds01-ca-vivobook-go-14-intel-n100-4gb-128gb-w11h";
        assertTrue(parser.isProductPage(url));
        assertFalse(parser.isProductPage("https://www.homegadgets.ca/laptops/acer"));
        assertTrue(parser.shouldFollow("https://www.homegadgets.ca/laptops?page=3"));

        String html = """
                <script type="application/ld+json">[{"@type":"Organization","name":"HG"},{"@type":"Product",
                 "name":"ASUS Vivobook Go 14'' Intel N100 4GB 128GB W11H","brand":{"@type":"Brand","name":"ASUS"},
                 "offers":{"@type":"AggregateOffer","lowPrice":"280.00","highPrice":"310.00"}}]</script>""";
        Laptop l = parser.parseProduct(url, Jsoup.parse(html, url)).orElseThrow();
        assertEquals(new BigDecimal("280.00"), l.getPriceCad());
        assertEquals(4, l.getRamGb());
        assertEquals(128, l.getStorageGb());
        assertEquals("Intel N-series", l.getCpuFamily());

        String bag = """
                <script type="application/ld+json">{"@type":"Product","name":"Laptop Backpack 15 inch",
                 "offers":{"price":"49.99"}}</script>""";
        assertTrue(parser.parseProduct(url, Jsoup.parse(bag, url)).isEmpty());
    }
}
