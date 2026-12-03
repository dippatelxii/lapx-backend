package com.lapx.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "recently_viewed", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "laptop_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RecentlyViewed {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "laptop_id")
    private Laptop laptop;

    @Column(name = "viewed_at", nullable = false)
    private LocalDateTime viewedAt;
}
