package com.lapx.service;

import com.lapx.dto.response.DealDto;
import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.TopDealsResponse;
import com.lapx.engine.selection.CpuAgeEstimator;
import com.lapx.engine.selection.TopKSelector;
import com.lapx.entity.Laptop;
import com.lapx.exception.BadRequestException;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Top-K deals over all laptops with a price, optionally filtered.
 *   by = cheapest -> lowest price first
 *   by = value    -> highest value score first
 * Value score = spec points per $1,000, adjusted for age:
 *   points = RAM / 8 GB + storage / 512 GB + CPU tier (+1 for a dedicated GPU)
 *            (HDD and eMMC storage count half - they are much slower than an SSD)
 *   age factor = 1 - 0.06 per year since the processor came out, never below 0.25
 *                (unknown processor: 0.6)
 *   value = points * age factor / price * 1000
 * Example: 16 GB, 512 GB SSD, tier-5 CPU from 2024 at $800 -> (2 + 1 + 5) * 0.88 / 800 * 1000 = 8.8
 *
 * Data check: some scraped titles have typos ("512TB" instead of 512GB) or storage read as RAM,
 * which would put broken records at the top. Laptops with impossible specs are skipped and counted.
 */
@Service
@RequiredArgsConstructor
public class TopDealsService {

    private static final int MAX_K = 50;
    private static final int MIN_RAM_GB = 2;
    private static final int MAX_RAM_GB = 64;
    private static final int MIN_STORAGE_GB = 16;
    private static final int MAX_STORAGE_GB = 8192;

    private final LaptopRepository laptopRepository;

    public TopDealsResponse topDeals(String by, int k, Integer minRam, BigDecimal maxPrice, String brand) {
        String mode = by == null ? "value" : by.trim().toLowerCase();
        if (!mode.equals("value") && !mode.equals("cheapest")) {
            throw new BadRequestException("by must be 'value' or 'cheapest'");
        }
        if (k < 1 || k > MAX_K) throw new BadRequestException("k must be between 1 and " + MAX_K);

        long start = System.currentTimeMillis();
        List<Laptop> candidates = new ArrayList<>();
        int skipped = 0;
        for (Laptop l : laptopRepository.findAll()) {
            BigDecimal price = l.getPriceCad();
            if (price == null || price.signum() <= 0) continue;
            if (!plausibleSpecs(l)) {
                skipped++;
                continue;
            }
            if (minRam != null && (l.getRamGb() == null || l.getRamGb() < minRam)) continue;
            if (maxPrice != null && price.compareTo(maxPrice) > 0) continue;
            if (brand != null && !brand.isBlank() && !brand.equalsIgnoreCase(l.getBrand())) continue;
            candidates.add(l);
        }

        Comparator<Laptop> better = mode.equals("cheapest")
                ? Comparator.comparing(Laptop::getPriceCad)
                : Comparator.comparingDouble(TopDealsService::valueScore).reversed();

        TopKSelector.Result<Laptop> result = TopKSelector.topK(candidates, k, better);

        List<DealDto> deals = new ArrayList<>();
        int rank = 1;
        for (Laptop l : result.best()) {
            deals.add(new DealDto(rank++, LaptopDto.from(l), Math.round(valueScore(l) * 100) / 100.0,
                    CpuAgeEstimator.estimateYear(l.getCpuModel(), l.getTitle())));
        }
        int n = candidates.size();
        long sortEstimate = n < 2 ? 0 : Math.round(n * (Math.log(n) / Math.log(2)));
        long timeMs = System.currentTimeMillis() - start;

        return new TopDealsResponse(mode, k, n, skipped, result.comparisons(), sortEstimate, timeMs, deals);
    }

    /** False when RAM or storage is outside what a real laptop can have (a scraping or typing error). */
    static boolean plausibleSpecs(Laptop l) {
        Integer ram = l.getRamGb();
        Integer storage = l.getStorageGb();
        if (ram != null && (ram < MIN_RAM_GB || ram > MAX_RAM_GB)) return false;
        return storage == null || (storage >= MIN_STORAGE_GB && storage <= MAX_STORAGE_GB);
    }

    /** Spec points per $1,000, adjusted for processor age (see class comment). Missing specs count as 0. */
    static double valueScore(Laptop l) {
        double points = 0;
        if (l.getRamGb() != null) points += l.getRamGb() / 8.0;
        if (l.getStorageGb() != null) {
            String type = l.getStorageType() == null ? "" : l.getStorageType().toLowerCase();
            boolean slow = type.contains("hdd") || type.contains("emmc");
            points += (l.getStorageGb() / 512.0) * (slow ? 0.5 : 1.0);
        }
        if (l.getCpuTier() != null) points += l.getCpuTier();
        if (l.getGpuType() != null && l.getGpuType().toLowerCase().contains("dedicated")) points += 1;
        return points * ageFactor(l) / l.getPriceCad().doubleValue() * 1000;
    }

    static double ageFactor(Laptop l) {
        Integer year = CpuAgeEstimator.estimateYear(l.getCpuModel(), l.getTitle());
        if (year == null) return 0.6;
        int age = Math.max(0, Year.now().getValue() - year);
        return Math.max(0.25, 1 - 0.06 * age);
    }
}
