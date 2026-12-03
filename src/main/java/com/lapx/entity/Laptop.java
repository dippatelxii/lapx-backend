package com.lapx.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One scraped offer: a single laptop listing on a single retailer.
 * Listings of the same physical laptop on different sites share {@link #groupId}.
 */
@Entity
@Table(name = "laptops")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Laptop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lapx_id", nullable = false, unique = true)
    private String lapxId;

    @Column(name = "source_site", nullable = false)
    private String sourceSite;
    @Column(name = "source_domain")
    private String sourceDomain;
    @Column(name = "source_product_id")
    private String sourceProductId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String title;
    private String brand;
    private String series;
    private String model;
    private String condition;
    private String segment;
    @Column(name = "form_factor")
    private String formFactor;

    @Column(name = "price_cad")
    private BigDecimal priceCad;
    @Column(name = "shipping_cad")
    private BigDecimal shippingCad;
    @Column(name = "total_price_cad")
    private BigDecimal totalPriceCad;

    @Column(name = "cpu_brand")
    private String cpuBrand;
    @Column(name = "cpu_family")
    private String cpuFamily;
    @Column(name = "cpu_model")
    private String cpuModel;
    @Column(name = "cpu_tier")
    private Integer cpuTier;
    @Column(name = "gpu_model")
    private String gpuModel;
    @Column(name = "gpu_type")
    private String gpuType;

    @Column(name = "ram_gb")
    private Integer ramGb;
    @Column(name = "storage_gb")
    private Integer storageGb;
    @Column(name = "storage_type")
    private String storageType;

    @Column(name = "screen_in")
    private BigDecimal screenIn;
    private String resolution;
    @Column(name = "panel_type")
    private String panelType;
    private Boolean touchscreen;
    private String os;
    @Column(name = "release_year")
    private Integer releaseYear;

    @Column(name = "product_url", columnDefinition = "TEXT")
    private String productUrl;
    @Column(name = "scraped_date")
    private LocalDate scrapedDate;
    @Column(name = "match_key")
    private String matchKey;
    @Column(name = "group_id")
    private String groupId;
    @Column(name = "search_text", columnDefinition = "TEXT")
    private String searchText;
}
