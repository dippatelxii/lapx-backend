package com.lapx.service;

import com.lapx.dto.response.LaptopDto;
import com.lapx.dto.response.SimilarLaptopDto;
import com.lapx.entity.Laptop;
import com.lapx.repository.LaptopRepository;
import com.lapx.similarity.FeatureExtractor;
import com.lapx.similarity.FeatureVector;
import com.lapx.similarity.SimilarityMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * OPTIONAL FEATURE: Product similarity detection.
 * 1. extract feature vectors  2. compare the selected laptop with every other one (cosine + Euclidean)
 * 3. score  4. rank with a size-k min-heap  5. return the top k.
 * The same laptop sold on another site (same group_id) is a duplicate, not an alternative, so it is
 * excluded, and each other product appears once (its best-scoring offer).
 */
@Service
@RequiredArgsConstructor
public class SimilarityService {

    private final LaptopRepository laptopRepository;
    private final LaptopService laptopService;

    @Transactional(readOnly = true)
    public List<SimilarLaptopDto> findSimilar(Long laptopId, int limit) {
        int k = Math.max(1, Math.min(limit, 20));
        Laptop selected = laptopService.getEntity(laptopId);
        List<Laptop> all = laptopRepository.findAll();

        FeatureExtractor extractor = new FeatureExtractor();
        extractor.fit(all);
        double[] target = extractor.extract(selected).values();
        double maxDistance = FeatureExtractor.maxDistance();

        // best offer per product group
        Map<String, Scored> bestPerGroup = new HashMap<>();
        for (Laptop l : all) {
            if (l.getId().equals(selected.getId())) continue;
            if (selected.getGroupId() != null && selected.getGroupId().equals(l.getGroupId())) continue;
            FeatureVector v = extractor.extract(l);
            double score = SimilarityMetrics.combined(target, v.values(), maxDistance);
            String group = Objects.requireNonNullElse(l.getGroupId(), "id:" + l.getId());
            double priceGap = selected.getPriceCad() == null || l.getPriceCad() == null ? Double.MAX_VALUE
                    : selected.getPriceCad().subtract(l.getPriceCad()).abs().doubleValue();
            bestPerGroup.merge(group, new Scored(l, score, priceGap), (a, b) -> BETTER_LAST.compare(b, a) > 0 ? b : a);
        }

        PriorityQueue<Scored> minHeap = new PriorityQueue<>(BETTER_LAST);
        for (Scored s : bestPerGroup.values()) {
            minHeap.add(s);
            if (minHeap.size() > k) minHeap.poll();
        }
        List<Scored> top = new ArrayList<>(minHeap);
        top.sort(BETTER_LAST.reversed());
        return top.stream()
                .map(s -> new SimilarLaptopDto(LaptopDto.from(s.laptop()), Math.round(s.score() * 1000) / 1000.0))
                .toList();
    }

    /** Higher score is better; on equal score the closer price is better. "Worst" sorts first (min-heap order). */
    private static final Comparator<Scored> BETTER_LAST = Comparator.comparingDouble(Scored::score)
            .thenComparing(Comparator.comparingDouble(Scored::priceGap).reversed());

    private record Scored(Laptop laptop, double score, double priceGap) {}
}
