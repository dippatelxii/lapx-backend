package com.lapx.dto.response;

/**
 * Outcome of crawling one retailer.
 * @param blocked true when the site refused automated access (HTTP 403 / bot challenge)
 */
public record CrawlResultDto(String site, int pagesVisited, int productsParsed, int saved,
                             int skippedByRobots, boolean blocked, String message) {}
