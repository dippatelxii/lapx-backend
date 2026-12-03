package com.lapx.service;

import com.lapx.config.LapxProperties;
import com.lapx.crawler.CrawlStats;
import com.lapx.crawler.WebCrawler;
import com.lapx.crawler.parser.SiteParser;
import com.lapx.dto.response.CrawlResultDto;
import com.lapx.engine.SearchEngine;
import com.lapx.entity.Laptop;
import com.lapx.exception.BadRequestException;
import com.lapx.regex.DataValidator;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Runs the crawler for one or all retailers, upserts the parsed laptops, then rebuilds the search engine.
 * A known product URL is updated in place (fresh price, keeps its group_id); a new one is inserted.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrawlerService {

    private final WebCrawler webCrawler;
    private final List<SiteParser> siteParsers;
    private final LaptopRepository laptopRepository;
    private final SearchEngine searchEngine;
    private final LapxProperties properties;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public List<CrawlResultDto> crawl(String siteName, Integer maxPages) {
        List<SiteParser> targets = siteParsers.stream()
                .filter(p -> siteName == null || siteName.isBlank() || p.siteName().equalsIgnoreCase(siteName.trim()))
                .toList();
        if (targets.isEmpty()) throw new BadRequestException("Unknown site: " + siteName + ". Available: " + availableSites());
        int budget = maxPages == null || maxPages <= 0 ? properties.crawler().maxPages()
                : Math.min(maxPages, properties.crawler().maxPages());

        if (!running.compareAndSet(false, true)) throw new BadRequestException("A crawl is already running");
        try {
            List<CrawlResultDto> results = new ArrayList<>();
            for (SiteParser parser : targets) results.add(crawlSite(parser, budget));
            searchEngine.build(laptopRepository.findAll());
            return results;
        } finally {
            running.set(false);
        }
    }

    private CrawlResultDto crawlSite(SiteParser parser, int budget) {
        AtomicInteger parsed = new AtomicInteger(), saved = new AtomicInteger();
        int visited = 0, skipped = 0;
        boolean blocked = false;
        List<String> fromSitemaps = new ArrayList<>();
        for (String sitemap : parser.sitemapUrls()) {
            fromSitemaps.addAll(webCrawler.readSitemap(sitemap, parser::acceptSitemap, parser::isProductPage, budget));
        }
        for (String seed : parser.seedUrls()) {
            int remaining = budget - visited;
            if (remaining <= 0 || blocked) break;
            List<String> known = visited == 0 ? fromSitemaps : List.of();
            CrawlStats stats = webCrawler.crawl(seed, known, remaining, parser::shouldFollow, parser::isProductPage, page -> {
                if (!parser.isProductPage(page.url())) return;
                parser.parseProduct(page.url(), page.document()).ifPresent(laptop -> {
                    parsed.incrementAndGet();
                    try {
                        if (upsert(parser, laptop)) saved.incrementAndGet();
                    } catch (Exception e) {
                        log.warn("Could not save {}: {}", page.url(), e.getMessage());
                    }
                });
            });
            visited += stats.pagesVisited();
            skipped += stats.skippedByRobots();
            blocked = stats.blocked();
        }
        String message = blocked && visited == 0
                ? parser.siteName() + " blocks automated requests (bot protection); its data comes from the CSV import"
                : blocked ? "Stopped early: the site started blocking requests"
                : "OK";
        return new CrawlResultDto(parser.siteName(), visited, parsed.get(), saved.get(), skipped, blocked, message);
    }

    /** @return true when a row was inserted or updated */
    boolean upsert(SiteParser parser, Laptop parsed) {
        if (!DataValidator.isValidUrl(parsed.getProductUrl())) return false;
        Optional<Laptop> existing = laptopRepository.findFirstByProductUrl(parsed.getProductUrl());
        if (existing.isPresent()) {
            Laptop l = existing.get();
            l.setPriceCad(parsed.getPriceCad());
            l.setTitle(parsed.getTitle());
            l.setScrapedDate(parsed.getScrapedDate());
            // only fill gaps, never overwrite curated CSV specs with regex guesses
            if (l.getRamGb() == null) l.setRamGb(parsed.getRamGb());
            if (l.getStorageGb() == null) l.setStorageGb(parsed.getStorageGb());
            if (l.getCpuModel() == null) { l.setCpuModel(parsed.getCpuModel()); l.setCpuFamily(parsed.getCpuFamily()); }
            if (l.getScreenIn() == null) l.setScreenIn(parsed.getScreenIn());
            laptopRepository.save(l);
            return true;
        }
        parsed.setLapxId(newLapxId(parser, parsed));
        parsed.setMatchKey(matchKey(parsed));
        parsed.setGroupId(laptopRepository.findFirstByMatchKeyAndGroupIdIsNotNull(parsed.getMatchKey())
                .map(Laptop::getGroupId)
                .orElse("G" + String.format("%08x", parsed.getMatchKey().hashCode())));
        parsed.setSearchText(searchText(parsed));
        laptopRepository.save(parsed);
        return true;
    }

    public List<String> availableSites() {
        return siteParsers.stream().map(SiteParser::siteName).toList();
    }

    private String newLapxId(SiteParser parser, Laptop l) {
        String id = l.getSourceProductId() == null ? Integer.toHexString(l.getProductUrl().hashCode()) : l.getSourceProductId();
        String base = (parser.idPrefix() + "-W" + id.replaceAll("[^A-Za-z0-9-]", "")).toUpperCase(Locale.ROOT);
        if (base.length() > 28) base = base.substring(0, 28);
        String candidate = base;
        for (int i = 2; laptopRepository.existsByLapxId(candidate); i++) candidate = base + "-" + i;
        return candidate;
    }

    /** brand|series|cpu|ram|storage|screen|condition, normalised - same key => same product on different sites. */
    static String matchKey(Laptop l) {
        return Stream.of(l.getBrand(), l.getSeries(), l.getCpuModel(), str(l.getRamGb()), str(l.getStorageGb()),
                        l.getScreenIn() == null ? null : l.getScreenIn().stripTrailingZeros().toPlainString(), l.getCondition())
                .map(v -> v == null ? "" : v.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9.]", ""))
                .collect(Collectors.joining("|"));
    }

    private static String searchText(Laptop l) {
        return Stream.of(l.getTitle(), l.getBrand(), l.getSeries(), l.getCpuModel(), l.getOs(), l.getCondition(),
                        l.getRamGb() == null ? null : l.getRamGb() + "gb ram",
                        l.getStorageGb() == null ? null : l.getStorageGb() + "gb " + (l.getStorageType() == null ? "" : l.getStorageType()))
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" ")).toLowerCase(Locale.ROOT);
    }

    private static String str(Integer i) {
        return i == null ? null : i.toString();
    }
}
