package com.lapx.filter;

import com.lapx.dto.request.LaptopFilterRequest;
import com.lapx.engine.Tokenizer;
import com.lapx.entity.Laptop;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * OPTIONAL FEATURE: Advanced multi-criteria filtering.
 * Builds one SQL WHERE clause from every filter that is set: criteria are ANDed together, and the
 * values inside a list criterion are ORed (brand = Lenovo OR Dell).
 */
public final class LaptopSpecifications {

    private LaptopSpecifications() {}

    public static Specification<Laptop> fromFilter(LaptopFilterRequest f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();

            if (f.minPrice() != null) p.add(cb.greaterThanOrEqualTo(root.get("priceCad"), f.minPrice()));
            if (f.maxPrice() != null) p.add(cb.lessThanOrEqualTo(root.get("priceCad"), f.maxPrice()));
            if (f.minRam() != null) p.add(cb.greaterThanOrEqualTo(root.get("ramGb"), f.minRam()));
            if (f.minStorage() != null) p.add(cb.greaterThanOrEqualTo(root.get("storageGb"), f.minStorage()));
            if (f.minScreen() != null) p.add(cb.greaterThanOrEqualTo(root.get("screenIn"), f.minScreen()));

            // "SSD" also matches hybrid "SSD+HDD" / "SSD+eMMC"
            if (notBlank(f.storageType())) {
                p.add(cb.like(cb.lower(root.get("storageType")), "%" + f.storageType().toLowerCase(Locale.ROOT) + "%"));
            }
            if (notBlank(f.condition())) {
                p.add(cb.equal(cb.lower(root.get("condition")), f.condition().toLowerCase(Locale.ROOT)));
            }
            addIn(p, cb.lower(root.get("cpuFamily")), f.cpu());
            addIn(p, cb.lower(root.get("brand")), f.brand());
            addIn(p, cb.lower(root.get("sourceSite")), f.site());

            // optional keyword filter on the browse page: every word must appear in search_text
            if (notBlank(f.q())) {
                Expression<String> text = cb.lower(cb.coalesce(root.get("searchText"), root.get("title")));
                for (String token : Tokenizer.tokenize(f.q())) {
                    p.add(cb.like(text, "%" + token.replace("%", "").replace("_", "") + "%"));
                }
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static void addIn(List<Predicate> p, Expression<String> column, List<String> values) {
        if (values == null) return;
        List<String> cleaned = values.stream().filter(LaptopSpecifications::notBlank)
                .map(v -> v.trim().toLowerCase(Locale.ROOT)).toList();
        if (!cleaned.isEmpty()) p.add(column.in(cleaned));
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
