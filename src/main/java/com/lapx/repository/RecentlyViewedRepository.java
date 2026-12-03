package com.lapx.repository;

import com.lapx.entity.RecentlyViewed;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RecentlyViewedRepository extends JpaRepository<RecentlyViewed, Long> {

    @Query("select r from RecentlyViewed r join fetch r.laptop where r.user.id = :userId order by r.viewedAt desc")
    List<RecentlyViewed> findWithLaptopByUserId(@Param("userId") Long userId, Pageable pageable);

    Optional<RecentlyViewed> findByUserIdAndLaptopId(Long userId, Long laptopId);
}
