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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

/** Search frequency (global, per word) + search history (per user, whole query). */
@Service
@RequiredArgsConstructor
public class SearchHistoryService {

    private final SearchHistoryRepository historyRepository;
    private final SearchFrequencyRepository frequencyRepository;

    /** Increment the global counter for each distinct word; append to the user's history if logged in. */
    @Transactional
    public void record(String query, Optional<User> user) {
        for (String term : new LinkedHashSet<>(Tokenizer.tokenize(query))) {
            frequencyRepository.increment(term);
        }
        user.ifPresent(u -> historyRepository.save(SearchHistory.builder().user(u).query(query.trim()).build()));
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
