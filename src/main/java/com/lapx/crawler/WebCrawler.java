package com.lapx.crawler;

import com.lapx.config.LapxProperties;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Connection;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Deque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MANDATORY FEATURE: Web crawler.
 *
 * Breadth-first crawl from a seed URL: a queue of URLs to visit and a visited set. It stays on the
 * seed's host, obeys robots.txt (and its Crawl-delay), waits between requests, and stops at
 * {@code maxPages} or as soon as the site blocks automated access. Product pages are visited before
 * other pages so a small page budget still yields products.
 */
@Slf4j
@Component
public class WebCrawler {

    private static final int TIMEOUT_MS = 15_000;
    private static final long MAX_DELAY_MS = 10_000;
    private static final int MAX_CONSECUTIVE_BLOCKS = 3;

    private final LapxProperties properties;
    private final HtmlParser htmlParser = new HtmlParser();
    private final Map<String, RobotsTxt> robotsCache = new ConcurrentHashMap<>();

    public WebCrawler(LapxProperties properties) {
        this.properties = properties;
    }

    /**
     * @param shouldVisit which discovered links to follow (listing + product pages of this site)
     * @param isPriority  links visited first (product pages)
     * @param onPage      called for every successfully fetched page
     */
    public CrawlStats crawl(String seedUrl, int maxPages, Predicate<String> shouldVisit,
                            Predicate<String> isPriority, Consumer<CrawledPage> onPage) {
        return crawl(seedUrl, List.of(), maxPages, shouldVisit, isPriority, onPage);
    }

    /**
     * @param knownProductUrls product URLs already known (e.g. from a sitemap); visited before anything else
     */
    public CrawlStats crawl(String seedUrl, Collection<String> knownProductUrls, int maxPages, Predicate<String> shouldVisit,
                            Predicate<String> isPriority, Consumer<CrawledPage> onPage) {
        String host = host(seedUrl);
        RobotsTxt robots = robotsFor(seedUrl);
        long delay = Math.min(Math.max(properties.crawler().delayMs(), robots.crawlDelayMs()), MAX_DELAY_MS);

        Deque<String> priorityQueue = new ArrayDeque<>();
        Deque<String> queue = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        for (String u : knownProductUrls) {
            if (host.equalsIgnoreCase(host(u)) && seen.add(u)) priorityQueue.add(u);
        }
        if (seen.add(seedUrl)) queue.add(seedUrl);

        int visited = 0, failed = 0, skipped = 0, consecutiveBlocks = 0;
        boolean blocked = false;

        while (visited < maxPages && (!priorityQueue.isEmpty() || !queue.isEmpty())) {
            String url = !priorityQueue.isEmpty() ? priorityQueue.poll() : queue.poll();
            if (!robots.isAllowed(pathAndQuery(url))) { skipped++; continue; }

            if (visited > 0 || failed > 0) sleep(delay);
            try {
                Document doc = fetch(url);
                if (isBotChallenge(doc)) throw new BlockedException();
                consecutiveBlocks = 0;
                visited++;

                Set<String> links = htmlParser.extractLinks(doc);
                onPage.accept(new CrawledPage(url, doc.title(), htmlParser.extractText(doc), links, doc));

                for (String link : links) {
                    if (!host.equalsIgnoreCase(host(link)) || !shouldVisit.test(link) || !seen.add(link)) continue;
                    (isPriority.test(link) ? priorityQueue : queue).add(link);
                }
            } catch (BlockedException | HttpStatusException e) {
                int status = e instanceof HttpStatusException h ? h.getStatusCode() : 403;
                if (status == 403 || status == 429 || status == 503) {
                    consecutiveBlocks++;
                    log.warn("{} blocked the crawler (HTTP {}) at {}", host, status, url);
                    if (visited == 0 || consecutiveBlocks >= MAX_CONSECUTIVE_BLOCKS) { blocked = true; break; }
                } else {
                    failed++;
                    log.debug("HTTP {} for {}", status, url);
                }
            } catch (Exception e) {
                failed++;
                log.debug("Failed to fetch {}: {}", url, e.getMessage());
            }
        }
        log.info("Crawl of {} finished: visited={}, failed={}, robotsSkipped={}, blocked={}",
                host, visited, failed, skipped, blocked);
        return new CrawlStats(visited, failed, skipped, blocked);
    }

    /**
     * Reads an XML sitemap (or sitemap index, one level deep) and returns the page URLs that pass {@code keep}.
     * Stops after {@code limit} URLs.
     */
    public List<String> readSitemap(String sitemapUrl, Predicate<String> acceptChildSitemap, Predicate<String> keep, int limit) {
        Set<String> result = new LinkedHashSet<>();
        RobotsTxt robots = robotsFor(sitemapUrl);
        try {
            Document xml = fetchXml(sitemapUrl);
            List<String> children = new ArrayList<>();
            for (Element loc : xml.select("sitemap > loc")) children.add(loc.text().trim());
            if (children.isEmpty()) {
                collectUrls(xml, keep, robots, result, limit);
            } else {
                for (String child : children) {
                    if (result.size() >= limit) break;
                    if (!acceptChildSitemap.test(child)) continue;
                    sleep(properties.crawler().delayMs());
                    collectUrls(fetchXml(child), keep, robots, result, limit);
                }
            }
        } catch (Exception e) {
            log.warn("Could not read sitemap {}: {}", sitemapUrl, e.getMessage());
        }
        log.info("Sitemap {} -> {} product URLs", sitemapUrl, result.size());
        return new ArrayList<>(result);
    }

    private void collectUrls(Document xml, Predicate<String> keep, RobotsTxt robots, Set<String> out, int limit) {
        for (Element loc : xml.select("url > loc")) {
            if (out.size() >= limit) return;
            String u = loc.text().trim();
            if (keep.test(u) && robots.isAllowed(pathAndQuery(u))) out.add(u);
        }
    }

    private Document fetchXml(String url) throws Exception {
        String body = Jsoup.connect(url).userAgent(properties.crawler().userAgent()).timeout(30_000)
                .maxBodySize(0).ignoreContentType(true).execute().body();
        return Jsoup.parse(body, url, Parser.xmlParser());
    }

    private Document fetch(String url) throws Exception {
        return Jsoup.connect(url)
                .userAgent(properties.crawler().userAgent())
                .timeout(TIMEOUT_MS)
                .followRedirects(true)
                .method(Connection.Method.GET)
                .get();
    }

    private RobotsTxt robotsFor(String url) {
        URI u = URI.create(url);
        String base = u.getScheme() + "://" + u.getHost();
        return robotsCache.computeIfAbsent(base, b -> {
            try {
                Connection.Response res = Jsoup.connect(b + "/robots.txt")
                        .userAgent(properties.crawler().userAgent())
                        .ignoreContentType(true).ignoreHttpErrors(true).timeout(TIMEOUT_MS).execute();
                if (res.statusCode() >= 500) return RobotsTxt.disallowAll();
                if (res.statusCode() >= 400) return RobotsTxt.allowAll();   // no robots.txt (or blocked) -> no rules
                return RobotsTxt.parse(res.body(), agentToken());
            } catch (Exception e) {
                log.debug("robots.txt unavailable for {}: {}", b, e.getMessage());
                return RobotsTxt.allowAll();
            }
        });
    }

    /** "Mozilla/5.0 (compatible; LapXBot/1.0)" -> "LapXBot" */
    private String agentToken() {
        Matcher m = Pattern.compile("([A-Za-z]+Bot)").matcher(properties.crawler().userAgent());
        return m.find() ? m.group(1) : "*";
    }

    private static boolean isBotChallenge(Document doc) {
        String t = doc.title().toLowerCase(Locale.ROOT);
        return t.contains("just a moment") || t.contains("attention required") || t.contains("access denied");
    }

    private static String host(String url) {
        try { return URI.create(url).getHost(); } catch (Exception e) { return ""; }
    }

    private static String pathAndQuery(String url) {
        URI u = URI.create(url);
        String path = u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath();
        return u.getRawQuery() == null ? path : path + "?" + u.getRawQuery();
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static class BlockedException extends Exception {}
}
