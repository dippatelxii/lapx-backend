package com.lapx.crawler.parser;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * homegadgets.ca - product pages carry schema.org Product JSON-LD with an AggregateOffer (verified Dec 2026).
 * Product URL: /laptops/asus-l1404ga-ds01-ca-vivobook-go-14-intel-n100-4gb-128gb-w11h
 * Listing:     /laptops?page=N and brand pages such as /laptops/acer
 */
@Component
public class HomeGadgetsParser extends AbstractSiteParser {

    /** product slugs are long and hyphenated; brand pages (/laptops/acer) are not */
    private static final Pattern PRODUCT = Pattern.compile(
            "^https://www\\.homegadgets\\.ca/laptops/([a-z0-9]+(?:-[a-z0-9]+){2,})$");
    private static final Pattern LISTING = Pattern.compile(
            "^https://www\\.homegadgets\\.ca/laptops(/[a-z0-9]+)?(\\?page=\\d+)?$");

    @Override public String siteName() { return "HomeGadgets"; }
    @Override public String idPrefix() { return "HG"; }
    @Override protected String domain() { return "homegadgets.ca"; }

    @Override
    public List<String> seedUrls() {
        return List.of("https://www.homegadgets.ca/laptops");
    }

    @Override public boolean isProductPage(String url) { return PRODUCT.matcher(canonicalUrl(url)).matches(); }
    @Override public boolean shouldFollow(String url) { return isProductPage(url) || LISTING.matcher(url).matches(); }
    @Override protected String productIdFromUrl(String url) { return lastPathSegment(url); }
}
