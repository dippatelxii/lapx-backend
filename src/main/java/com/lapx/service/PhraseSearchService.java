package com.lapx.service;

import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.PhraseMatchDto;
import com.lapx.dto.response.PhraseSearchResponse;
import com.lapx.engine.matching.KmpMatcher;
import com.lapx.entity.Laptop;
import com.lapx.exception.BadRequestException;
import com.lapx.repository.LaptopRepository;
import com.lapx.sorting.SortAlgorithms;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Exact phrase search over laptop titles using KMP (case-insensitive).
 * Unlike keyword search (inverted index), this keeps word order: "16gb ddr5" only matches
 * titles where those words appear together, in that order.
 */
@Service
@RequiredArgsConstructor
public class PhraseSearchService {

    private static final int MIN_LENGTH = 2;
    private static final int MAX_LENGTH = 100;
    private static final int MAX_LIMIT = 100;

    private final LaptopRepository laptopRepository;

    public PhraseSearchResponse search(String phrase, int limit) {
        String pattern = phrase == null ? "" : phrase.trim().toLowerCase(Locale.ROOT);
        if (pattern.length() < MIN_LENGTH || pattern.length() > MAX_LENGTH) {
            throw new BadRequestException("Phrase must be " + MIN_LENGTH + " to " + MAX_LENGTH + " characters");
        }
        int cappedLimit = Math.max(1, Math.min(limit, MAX_LIMIT));

        long start = System.currentTimeMillis();
        List<Laptop> laptops = laptopRepository.findAll();
        List<Laptop> matched = new ArrayList<>();
        List<List<Integer>> positionsOf = new ArrayList<>();
        long kmpComparisons = 0;
        long charactersScanned = 0;
        int totalOccurrences = 0;

        for (Laptop laptop : laptops) {
            String title = laptop.getTitle() == null ? "" : laptop.getTitle().toLowerCase(Locale.ROOT);
            KmpMatcher.Result kmp = KmpMatcher.findAll(title, pattern);
            kmpComparisons += kmp.comparisons();
            charactersScanned += title.length();
            if (!kmp.positions().isEmpty()) {
                matched.add(laptop);
                positionsOf.add(kmp.positions());
                totalOccurrences += kmp.positions().size();
            }
        }

        // Cheapest first, using the project's merge sort (stable).
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < matched.size(); i++) order.add(i);
        Comparator<Integer> byPrice = Comparator.comparing(
                i -> matched.get(i).getPriceCad(), Comparator.nullsLast(Comparator.<BigDecimal>naturalOrder()));
        order = SortAlgorithms.mergeSort(order, byPrice);

        List<PhraseMatchDto> results = new ArrayList<>();
        for (int k = 0; k < order.size() && k < cappedLimit; k++) {
            int i = order.get(k);
            results.add(new PhraseMatchDto(LaptopDto.from(matched.get(i)), positionsOf.get(i)));
        }
        long timeMs = System.currentTimeMillis() - start;

        return new PhraseSearchResponse(phrase.trim(), laptops.size(), matched.size(), totalOccurrences,
                kmpComparisons, charactersScanned, timeMs, results);
    }
}
