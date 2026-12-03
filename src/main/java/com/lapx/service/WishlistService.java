package com.lapx.service;

import com.lapx.dto.response.LaptopDto;
import com.lapx.entity.User;
import com.lapx.entity.WishlistItem;
import com.lapx.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** OPTIONAL FEATURE: Wishlist / saved laptops. */
@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final LaptopService laptopService;

    @Transactional(readOnly = true)
    public List<LaptopDto> list(User user) {
        return wishlistRepository.findWithLaptopByUserId(user.getId()).stream()
                .map(w -> LaptopDto.from(w.getLaptop())).toList();
    }

    @Transactional(readOnly = true)
    public List<Long> savedIds(User user) {
        return wishlistRepository.findLaptopIdsByUserId(user.getId());
    }

    /** Idempotent: saving an already-saved laptop does nothing. */
    @Transactional
    public void add(User user, Long laptopId) {
        if (wishlistRepository.existsByUserIdAndLaptopId(user.getId(), laptopId)) return;
        wishlistRepository.save(WishlistItem.builder().user(user).laptop(laptopService.getEntity(laptopId)).build());
    }

    @Transactional
    public void remove(User user, Long laptopId) {
        wishlistRepository.findByUserIdAndLaptopId(user.getId(), laptopId).ifPresent(wishlistRepository::delete);
    }
}
