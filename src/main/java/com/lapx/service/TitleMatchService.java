package com.lapx.service;

import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.TitleMatchDto;
import com.lapx.dto.response.TitleMatchResponse;
import com.lapx.engine.Tokenizer;
import com.lapx.engine.matching.LcsMatcher;
import com.lapx.entity.Laptop;
import com.lapx.exception.BadRequestException;
import com.lapx.exception.ResourceNotFoundException;
import com.lapx.repository.LaptopRepository;
import com.lapx.sorting.SortAlgorithms;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Finds listings of the same laptop on other retailers by comparing titles with LCS.
 * Only listings of the same brand on a different site are compared, which keeps the
 * O(n * m) DP cheap and avoids matching two different brands that share generic words.
 * Listings whose known specs disagree (RAM, storage, CPU model) are skipped first: titles of
 * an 8 GB and a 16 GB version of the same model are almost identical, but they are not the same laptop.
 */
@Service
@RequiredArgsConstructor
public class TitleMatchService {

    /** Words that every laptop title has; they would inflate the score without saying anything. */
    private static final Set<String> FILLER = Set.of(
            "laptop", "notebook", "computer", "pc", "with", "and", "the", "for", "in", "-", "|", "inch");

    private final LaptopRepository laptopRepository;

    public TitleMatchResponse findMatches(Long id, double minScore, int limit) {
        if (minScore < 0 || minScore > 1) throw new BadRequestException("minScore must be between 0 and 1");
        int cappedLimit = Math.max(1, Math.min(limit, 50));

        Laptop target = laptopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Laptop " + id + " not found"));
        List<String> targetWords = words(target.getTitle());

        long start = System.currentTimeMillis();
        List<TitleMatchDto> matches = new ArrayList<>();
        int compared = 0;
        for (Laptop other : laptopRepository.findAll()) {
            if (other.getId().equals(target.getId())) continue;
            if (Objects.equals(other.getSourceSite(), target.getSourceSite())) continue;   // other retailers only
            if (target.getBrand() != null && !target.getBrand().equalsIgnoreCase(other.getBrand())) continue;
            if (!specsAgree(target, other)) continue;

            compared++;
            LcsMatcher.Result r = LcsMatcher.compare(targetWords, words(other.getTitle()));
            if (r.score() >= minScore) {
                boolean sameGroup = target.getGroupId() != null && target.getGroupId().equals(other.getGroupId());
                matches.add(new TitleMatchDto(LaptopDto.from(other), Math.round(r.score() * 100) / 100.0,
                        r.commonWords(), sameGroup));
            }
        }

        // Best score first (project merge sort), then keep the top ones.
        matches = SortAlgorithms.mergeSort(matches, Comparator.comparingDouble(TitleMatchDto::score).reversed());
        if (matches.size() > cappedLimit) matches = matches.subList(0, cappedLimit);
        long timeMs = System.currentTimeMillis() - start;

        return new TitleMatchResponse(LaptopDto.from(target), compared, minScore, timeMs, matches);
    }

    /** True unless a spec known on both listings is different. Unknown (null) specs never block a match. */
    static boolean specsAgree(Laptop a, Laptop b) {
        return agree(a.getRamGb(), b.getRamGb())
                && agree(a.getStorageGb(), b.getStorageGb())
                && agree(lower(a.getCpuModel()), lower(b.getCpuModel()));
    }

    private static boolean agree(Object x, Object y) {
        return x == null || y == null || x.equals(y);
    }

    private static String lower(String s) {
        return s == null ? null : s.trim().toLowerCase(java.util.Locale.ROOT);
    }

    /** Project tokenizer, minus filler words. */
    static List<String> words(String title) {
        return Tokenizer.tokenize(title).stream().filter(w -> !FILLER.contains(w)).toList();
    }
}
