package com.lapx.crawler.parser;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * pc-canada.com - product URL: /item/asus-expertbook-p1-p1503-business-laptop/p1503cvar-h38512-cb
 * NOTE (Dec 2026): pc-canada.com answers plain HTTP clients with a Cloudflare bot challenge (HTTP 403),
 * so the crawler reports this site as blocked and its data comes from the CSV import.
 */
@Component
public class PcCanadaParser extends AbstractSiteParser {

    private static final Pattern PRODUCT = Pattern.compile("^https://www\\.pc-canada\\.com/item/[^/]+/([^/?#]+)$");
    private static final Pattern LISTING = Pattern.compile("^https://www\\.pc-canada\\.com/[a-z/-]*laptops[a-z/-]*(\\?.*)?$");

    @Override public String siteName() { return "PC Canada"; }
    @Override public String idPrefix() { return "PC"; }
    @Override protected String domain() { return "pc-canada.com"; }

    @Override
    public List<String> seedUrls() {
        return List.of("https://www.pc-canada.com/c/laptops");
    }

    @Override public boolean isProductPage(String url) { return PRODUCT.matcher(canonicalUrl(url)).matches(); }
    @Override public boolean shouldFollow(String url) { return isProductPage(url) || LISTING.matcher(url).matches(); }
    @Override protected String productIdFromUrl(String url) { return firstGroup(PRODUCT, url); }
}
