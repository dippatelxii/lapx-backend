package com.lapx.service;

import com.lapx.dto.response.LaptopDto;
import com.lapx.entity.Laptop;
import com.lapx.entity.RecentlyViewed;
import com.lapx.entity.User;
import com.lapx.repository.RecentlyViewedRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** OPTIONAL FEATURE: Recently viewed laptops. One row per (user, laptop); viewing again moves it to the top. */
@Service
@RequiredArgsConstructor
public class RecentlyViewedService {

    private final RecentlyViewedRepository repository;

    @Transactional
    public void recordView(User user, Laptop laptop) {
        RecentlyViewed rv = repository.findByUserIdAndLaptopId(user.getId(), laptop.getId())
                .orElseGet(() -> RecentlyViewed.builder().user(user).laptop(laptop).build());
        rv.setViewedAt(LocalDateTime.now());
        repository.save(rv);
    }

    @Transactional(readOnly = true)
    public List<LaptopDto> list(User user, int limit) {
        return repository.findWithLaptopByUserId(user.getId(), PageRequest.of(0, Math.max(1, Math.min(limit, 50))))
                .stream().map(r -> LaptopDto.from(r.getLaptop())).toList();
    }
}
