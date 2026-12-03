package com.lapx.crawler.parser;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * newegg.ca - product URL: /asus-15-6-fhd-.../p/1TS-001A-0BJN9 (or /p/N82E1683...).
 * NOTE (Dec 2026): newegg.ca answers plain HTTP clients with a Cloudflare bot challenge (HTTP 403),
 * so the crawler reports this site as blocked and its data comes from the CSV import.
 */
@Component
public class NeweggParser extends AbstractSiteParser {

    private static final Pattern PRODUCT = Pattern.compile("^https://www\\.newegg\\.ca/(?:[^/]+/)?p/([A-Z0-9-]+)$");
    private static final Pattern LISTING = Pattern.compile(
            "^https://www\\.newegg\\.ca/(?:Laptops-Notebooks/SubCategory/ID-32|p/pl\\?.*N=100167732.*)(/Page-\\d+)?.*$");

    @Override public String siteName() { return "Newegg"; }
    @Override public String idPrefix() { return "NE"; }
    @Override protected String domain() { return "newegg.ca"; }

    @Override
    public List<String> seedUrls() {
        return List.of("https://www.newegg.ca/Laptops-Notebooks/SubCategory/ID-32");
    }

    @Override public boolean isProductPage(String url) { return PRODUCT.matcher(canonicalUrl(url)).matches(); }
    @Override public boolean shouldFollow(String url) { return isProductPage(url) || LISTING.matcher(url).matches(); }
    @Override protected String productIdFromUrl(String url) { return firstGroup(PRODUCT, url); }
}
