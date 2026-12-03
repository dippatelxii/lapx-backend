package com.lapx.repository;

import com.lapx.entity.SearchFrequency;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface SearchFrequencyRepository extends JpaRepository<SearchFrequency, String> {

    List<SearchFrequency> findAllByOrderBySearchCountDescLastSearchedDesc(Pageable pageable);

    /** Atomic upsert: first search inserts 1, later searches add 1 (safe under concurrent requests). */
    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO search_frequency (term, search_count, last_searched) VALUES (:term, 1, NOW())
            ON CONFLICT (term) DO UPDATE SET search_count = search_frequency.search_count + 1, last_searched = NOW()
            """, nativeQuery = true)
    void increment(@Param("term") String term);
}
