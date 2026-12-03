package com.lapx.crawler.parser;

import com.lapx.entity.Laptop;
import org.jsoup.nodes.Document;

import java.util.List;
import java.util.Optional;

/** One implementation per retailer: knows that site's URLs and how to read its product pages. */
public interface SiteParser {

    /** Display name stored in laptops.source_site, e.g. "Newegg". */
    String siteName();

    /** Prefix of lapx_id for this site, e.g. "NE" (matches the CSV ids NE-01944). */
    String idPrefix();

    /** Listing/category pages to start crawling from. */
    List<String> seedUrls();

    /**
     * XML sitemaps to read product URLs from. Needed for sites whose listing pages load products with
     * JavaScript (the HTML a crawler receives has no product links). Empty = discover by following links.
     */
    default List<String> sitemapUrls() {
        return List.of();
    }

    /** Which child sitemaps of a sitemap index to open (e.g. only the English ones). */
    default boolean acceptSitemap(String url) {
        return true;
    }

    /** Which discovered links the crawler should follow (listing pages + product pages). */
    boolean shouldFollow(String url);

    boolean isProductPage(String url);

    /** Parse a product page; empty when the page is not a laptop or lacks a title/price. */
    Optional<Laptop> parseProduct(String url, Document doc);
}
