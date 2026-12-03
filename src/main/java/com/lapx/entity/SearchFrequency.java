package com.lapx.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Global count of how many times a term was searched (feature: Search Frequency). */
@Entity
@Table(name = "search_frequency")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SearchFrequency {

    @Id
    private String term;

    @Column(name = "search_count", nullable = false)
    private long searchCount;

    @Column(name = "last_searched", nullable = false)
    private LocalDateTime lastSearched;
}
