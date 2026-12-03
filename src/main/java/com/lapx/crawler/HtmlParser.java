package com.lapx.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * MANDATORY FEATURE: HTML parser (jsoup).
 * Extracts visible text and outgoing links from a fetched page.
 */
public class HtmlParser {

    /** Visible text of the page (scripts, styles and hidden templates removed). */
    public String extractText(Document doc) {
        if (doc == null || doc.body() == null) return "";
        Document copy = doc.clone();
        copy.select("script, style, noscript, template, svg").remove();
        return copy.body().text();
    }

    /** Absolute http(s) links on the page, without #fragments, used by the crawler to discover new pages. */
    public Set<String> extractLinks(Document doc) {
        Set<String> links = new LinkedHashSet<>();
        if (doc == null) return links;
        for (Element a : doc.select("a[href]")) {
            String href = a.attr("abs:href");
            int hash = href.indexOf('#');
            if (hash >= 0) href = href.substring(0, hash);
            if (href.startsWith("http://") || href.startsWith("https://")) links.add(href);
        }
        return links;
    }

    public String title(Document doc) {
        return doc == null ? "" : doc.title();
    }
}
