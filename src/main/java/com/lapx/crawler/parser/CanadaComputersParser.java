package com.lapx.crawler.parser;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * canadacomputers.com - product pages carry schema.org Product JSON-LD (verified Dec 2026).
 * Product URL: /en/windows-laptops/274437/asus-vivobook-15-....html
 * Category pages load their products with JavaScript, so product URLs come from the XML sitemap
 * (sitemap.xml -> 1_en_N_sitemap.xml), which lists every laptop page.
 */
@Component
public class CanadaComputersParser extends AbstractSiteParser {

    private static final Pattern PRODUCT = Pattern.compile(
            "^https://www\\.canadacomputers\\.com/en/[a-z0-9-]*laptops[a-z0-9-]*/(\\d+)/[^/?#]+\\.html$");
    /** Category pages such as /en/98/windows-laptops (+ ?page=N). */
    private static final Pattern LISTING = Pattern.compile(
            "^https://www\\.canadacomputers\\.com/en/\\d+/[a-z0-9-]*laptops[a-z0-9-]*(\\?(page|p)=\\d+)?$");

    @Override public String siteName() { return "Canada Computers"; }
    @Override public String idPrefix() { return "CC"; }
    @Override protected String domain() { return "canadacomputers.com"; }

    @Override
    public List<String> seedUrls() {
        return List.of("https://www.canadacomputers.com/en/98/windows-laptops");
    }

    @Override
    public List<String> sitemapUrls() {
        return List.of("https://www.canadacomputers.com/sitemap.xml");
    }

    @Override
    public boolean acceptSitemap(String url) {
        return url.contains("_en_");   // English sitemaps only (the /qc/ French pages are duplicates)
    }

    @Override public boolean isProductPage(String url) { return PRODUCT.matcher(canonicalUrl(url)).matches(); }
    @Override public boolean shouldFollow(String url) { return isProductPage(url) || LISTING.matcher(url).matches(); }
    @Override protected String productIdFromUrl(String url) { return firstGroup(PRODUCT, url); }
}
