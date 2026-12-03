package com.lapx.repository;

import com.lapx.entity.Laptop;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface LaptopRepository extends JpaRepository<Laptop, Long>, JpaSpecificationExecutor<Laptop> {

    Optional<Laptop> findByLapxId(String lapxId);

    boolean existsByLapxId(String lapxId);

    Optional<Laptop> findFirstByProductUrl(String productUrl);

    /** An existing offer of the same laptop (same match key) - its group_id is reused for new offers. */
    Optional<Laptop> findFirstByMatchKeyAndGroupIdIsNotNull(String matchKey);

    /** All offers of the same laptop across retailers, cheapest first (core price comparison). */
    List<Laptop> findByGroupIdOrderByPriceCadAsc(String groupId);
}
