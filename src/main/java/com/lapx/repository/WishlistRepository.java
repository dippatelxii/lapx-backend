package com.lapx.repository;

import com.lapx.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {

    @Query("select w from WishlistItem w join fetch w.laptop where w.user.id = :userId order by w.createdAt desc")
    List<WishlistItem> findWithLaptopByUserId(@Param("userId") Long userId);

    @Query("select w.laptop.id from WishlistItem w where w.user.id = :userId")
    List<Long> findLaptopIdsByUserId(@Param("userId") Long userId);

    Optional<WishlistItem> findByUserIdAndLaptopId(Long userId, Long laptopId);

    boolean existsByUserIdAndLaptopId(Long userId, Long laptopId);
}
