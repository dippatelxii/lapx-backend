package com.lapx.service;

import com.lapx.config.LapxProperties;
import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.PageResponse;
import com.lapx.dto.response.PatternMatchDto;
import com.lapx.dto.response.RankedLaptopDto;
import com.lapx.dto.response.SearchFrequencyDto;
import com.lapx.dto.response.SearchResponse;
import com.lapx.dto.response.WordFrequencyDto;
import com.lapx.engine.SearchEngine;
import com.lapx.engine.Tokenizer;
import com.lapx.engine.frequency.FrequencyCounter;
import com.lapx.engine.ranking.RankedDocument;
import com.lapx.entity.Laptop;
import com.lapx.entity.User;
import com.lapx.exception.BadRequestException;
import com.lapx.regex.DataValidator;
import com.lapx.regex.PatternFinder;
import com.lapx.repository.LaptopRepository;
import com.lapx.sorting.SortAlgorithms;
import com.lapx.sorting.SortOption;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Keyword search pipeline:
 *   validate (regex) -> record search frequency + user history -> inverted index lookup -> page ranking
 *   -> optional price sort (merge sort) -> paginate -> spell-check suggestions for unknown words.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    /** Frequency count may only fetch pages from the four retailers (no arbitrary URLs -> no SSRF). */
    private static final Pattern ALLOWED_URL = Pattern.compile(
            "^https://(www\\.)?(canadacomputers\\.com|newegg\\.ca|pc-canada\\.com|homegadgets\\.ca)(/\\S*)?$",
            Pattern.CASE_INSENSITIVE);
    private static final int MAX_PATTERN_TEXT = 20_000;

    private final SearchEngine searchEngine;
    private final SearchHistoryService searchHistoryService;
    private final PaginationHelper paginationHelper;
    private final LaptopRepository laptopRepository;
    private final LapxProperties properties;

    public SearchResponse search(String query, Integer page, Integer size, SortOption sort, boolean record,
                                 String client, Optional<User> user) {
        if (query == null || query.isBlank()) throw new BadRequestException("Search query is required");
        String q = query.trim();
        if (!DataValidator.isValidQuery(q)) {
            throw new BadRequestException("Search may only contain letters, digits, spaces and . - + \" (max 100 characters)");
        }
        if (record) searchHistoryService.record(q, client, user);

        List<RankedDocument> ranked = searchEngine.search(q);
        if (sort == SortOption.PRICE_ASC || sort == SortOption.PRICE_DESC) {
            Comparator<RankedDocument> byPrice = Comparator.comparing(
                    (RankedDocument d) -> searchEngine.price(d.docId()),
                    Comparator.nullsLast(sort == SortOption.PRICE_ASC
                            ? Comparator.<BigDecimal>naturalOrder() : Comparator.<BigDecimal>reverseOrder()));
            ranked = SortAlgorithms.mergeSort(ranked, byPrice);   // stable: ties keep relevance order
        }

        int queryTerms = new LinkedHashSet<>(Tokenizer.tokenize(q)).size();
        int p = paginationHelper.page(page);
        int s = paginationHelper.size(size);
        PageResponse<RankedDocument> slice = PageResponse.ofList(ranked, p, s);

        // only the laptops on this page are loaded from the database
        Map<Long, Laptop> byId = laptopRepository.findAllById(slice.content().stream().map(RankedDocument::docId).toList())
                .stream().collect(Collectors.toMap(Laptop::getId, Function.identity()));
        List<RankedLaptopDto> content = slice.content().stream()
                .filter(d -> byId.containsKey(d.docId()))
                .map(d -> new RankedLaptopDto(LaptopDto.from(byId.get(d.docId())), d.score(), d.matchedTerms(), queryTerms))
                .toList();

        List<String> unknown = Tokenizer.tokenize(q).stream().filter(t -> !searchEngine.isKnownWord(t)).distinct().toList();
        List<String> suggestions = unknown.isEmpty() ? List.of() : correctedQueries(q, unknown);

        return new SearchResponse(q,
                new PageResponse<>(content, slice.page(), slice.size(), slice.totalElements(), slice.totalPages()),
                suggestions, unknown);
    }

    /**
     * Builds whole alternative queries: every unknown word is replaced by its best suggestion, and the
     * first unknown word also gets its next-best alternatives. "lenvo thinkpd" -> "lenovo thinkpad", ...
     */
    private List<String> correctedQueries(String query, List<String> unknown) {
        List<String> tokens = Tokenizer.tokenize(query);
        Map<String, List<String>> options = new java.util.HashMap<>();
        for (String u : unknown) options.put(u, searchEngine.suggest(u, 5));
        if (options.values().stream().allMatch(List::isEmpty)) return List.of();

        LinkedHashSet<String> result = new LinkedHashSet<>();
        String first = unknown.get(0);
        List<String> firstOptions = options.get(first).isEmpty() ? List.of(first) : options.get(first);
        for (String alt : firstOptions) {
            List<String> out = new ArrayList<>();
            for (String t : tokens) {
                if (t.equals(first)) out.add(alt);
                else if (options.containsKey(t) && !options.get(t).isEmpty()) out.add(options.get(t).get(0));
                else out.add(t);
            }
            result.add(String.join(" ", out));
        }
        return result.stream().limit(5).toList();
    }

    /** MANDATORY: word completion. */
    public List<String> autocomplete(String prefix, int limit) {
        if (prefix == null || prefix.isBlank()) return List.of();
        return searchEngine.complete(prefix.trim(), Math.max(1, Math.min(limit, 20)));
    }

    /** MANDATORY: spell checking. */
    public List<String> spellSuggestions(String word, int limit) {
        if (word == null || word.isBlank()) return List.of();
        return searchEngine.suggest(word.trim(), Math.max(1, Math.min(limit, 20)));
    }

    /**
     * MANDATORY: frequency count - occurrences of {@code word} in the page at {@code url}.
     * The live page is fetched first; if the retailer blocks automated requests, the stored text of that
     * listing is used instead (and the response says so).
     */
    public WordFrequencyDto wordFrequency(String word, String url) {
        if (word == null || word.isBlank()) throw new BadRequestException("word is required");
        if (url == null || !DataValidator.isValidUrl(url) || !ALLOWED_URL.matcher(url.trim()).matches()) {
            throw new BadRequestException("url must be a product page on canadacomputers.com, newegg.ca, pc-canada.com or homegadgets.ca");
        }
        String u = url.trim();
        try {
            Document doc = Jsoup.connect(u).userAgent(properties.http().userAgent()).timeout(10_000).get();
            if (!doc.title().toLowerCase().contains("just a moment")) {
                String text = doc.body() == null ? "" : doc.body().text();
                return new WordFrequencyDto(word, u, FrequencyCounter.count(word, text), "live page",
                        Tokenizer.tokenize(text).size());
            }
        } catch (Exception e) {
            log.debug("Could not fetch {}: {}", u, e.getMessage());
        }
        Laptop stored = laptopRepository.findFirstByProductUrl(u)
                .orElseThrow(() -> new BadRequestException("Could not fetch that page and it is not a known LapX listing"));
        String text = stored.getTitle() + " " + Optional.ofNullable(stored.getSearchText()).orElse("");
        return new WordFrequencyDto(word, u, FrequencyCounter.count(word, text), "stored listing",
                Tokenizer.tokenize(text).size());
    }

    /** MANDATORY: search frequency - most searched words. */
    public List<SearchFrequencyDto> topSearches(int limit) {
        return searchHistoryService.topSearches(limit);
    }

    public SearchFrequencyDto searchCount(String term) {
        return searchHistoryService.termFrequency(term);
    }

    /** MANDATORY: finding patterns using regex. */
    public List<PatternMatchDto> findPatterns(String text) {
        if (text == null || text.isBlank()) return List.of();
        if (text.length() > MAX_PATTERN_TEXT) throw new BadRequestException("Text is limited to " + MAX_PATTERN_TEXT + " characters");
        return PatternFinder.findAllPatterns(text).entrySet().stream()
                .map(e -> new PatternMatchDto(e.getKey().name(), e.getKey().pattern().pattern(), e.getValue()))
                .toList();
    }
}
