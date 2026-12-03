package com.lapx.crawler;

/**
 * @param blocked true when the site refused automated access (HTTP 403/429/503 or a bot-challenge page)
 */
public record CrawlStats(int pagesVisited, int failed, int skippedByRobots, boolean blocked) {}
