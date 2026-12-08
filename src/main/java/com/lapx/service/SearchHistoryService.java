package com.lapx.service;

import com.lapx.dto.response.SearchFrequencyDto;
import com.lapx.dto.response.SearchHistoryDto;
import com.lapx.engine.Tokenizer;
import com.lapx.entity.SearchHistory;
import com.lapx.entity.User;
import com.lapx.repository.SearchFrequencyRepository;
import com.lapx.repository.SearchHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Search frequency (global, per word) + search history (per user, whole query). */
@Service
@RequiredArgsConstructor
public class SearchHistoryService {

    private final SearchHistoryRepository historyRepository;
    private final SearchFrequencyRepository frequencyRepository;

    /**
     * The same search from the same user/browser within this window is counted once. Guards against
     * duplicate requests (double clicks, React StrictMode running effects twice in dev, retries).
     */
    private static final long DEDUPE_WINDOW_MS = Duration.ofSeconds(3).toMillis();
    private final Map<String, Long> recentSearches = new ConcurrentHashMap<>();

    /**
     * Increment the global counter for each distinct word; append to the user's history if logged in.
     * {@code client} identifies an anonymous caller (IP + user agent); logged-in users are keyed by id.
     */
    @Transactional
    public void record(String query, String client, Optional<User> user) {
        if (isDuplicate(query, client, user)) return;
        for (String term : new LinkedHashSet<>(Tokenizer.tokenize(query))) {
            frequencyRepository.increment(term);
        }
        user.ifPresent(u -> historyRepository.save(SearchHistory.builder().user(u).query(query.trim()).build()));
    }

    /** True if this exact search was already recorded for this caller within the dedupe window. */
    private boolean isDuplicate(String query, String client, Optional<User> user) {
        long now = System.currentTimeMillis();
        String who = user.map(u -> "user:" + u.getId()).orElse("anon:" + client);
        String key = who + "|" + String.join(" ", Tokenizer.tokenize(query.toLowerCase(Locale.ROOT)));

        // Drop expired entries so the map stays small
        if (recentSearches.size() > 1_000) recentSearches.values().removeIf(t -> now - t > DEDUPE_WINDOW_MS);

        // Atomic check-and-set: of two concurrent identical requests exactly one sees "not recent"
        boolean[] duplicate = {false};
        recentSearches.compute(key, (k, last) -> {
            if (last != null && now - last < DEDUPE_WINDOW_MS) { duplicate[0] = true; return last; }
            return now;
        });
        return duplicate[0];
    }

    @Transactional(readOnly = true)
    public List<SearchFrequencyDto> topSearches(int limit) {
        return frequencyRepository.findAllByOrderBySearchCountDescLastSearchedDesc(PageRequest.of(0, clamp(limit)))
                .stream().map(f -> new SearchFrequencyDto(f.getTerm(), f.getSearchCount(), f.getLastSearched()))
                .toList();
    }

    /** How many times one word has been searched (0 if never). */
    @Transactional(readOnly = true)
    public SearchFrequencyDto termFrequency(String term) {
        String t = Tokenizer.tokenize(term).stream().findFirst().orElse(term == null ? "" : term.trim().toLowerCase());
        return frequencyRepository.findById(t)
                .map(f -> new SearchFrequencyDto(f.getTerm(), f.getSearchCount(), f.getLastSearched()))
                .orElse(new SearchFrequencyDto(t, 0, null));
    }

    @Transactional(readOnly = true)
    public List<SearchHistoryDto> history(User user, int limit) {
        return historyRepository.findByUserIdOrderBySearchedAtDesc(user.getId(), PageRequest.of(0, clamp(limit)))
                .stream().map(h -> new SearchHistoryDto(h.getId(), h.getQuery(), h.getSearchedAt())).toList();
    }

    @Transactional
    public void clear(User user) {
        historyRepository.deleteByUserId(user.getId());
    }

    private static int clamp(int limit) {
        return Math.max(1, Math.min(limit, 100));
    }
}
