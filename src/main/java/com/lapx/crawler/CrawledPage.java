package com.lapx.crawler;

import org.jsoup.nodes.Document;

import java.util.Set;

/** A fetched page. {@code document} is kept so site parsers can read structured data from it. */
public record CrawledPage(String url, String title, String text, Set<String> links, Document document) {}
