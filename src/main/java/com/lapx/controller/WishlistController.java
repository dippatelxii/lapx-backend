package com.lapx.controller;

import com.lapx.dto.response.LaptopDto;
import com.lapx.security.CurrentUser;
import com.lapx.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;
    private final CurrentUser currentUser;

    @GetMapping
    public List<LaptopDto> list() {
        return wishlistService.list(currentUser.require());
    }

    /** Ids of saved laptops - lets the UI show a "Saved" state without loading the full list. */
    @GetMapping("/ids")
    public List<Long> ids() {
        return wishlistService.savedIds(currentUser.require());
    }

    @PostMapping("/{laptopId}")
    @ResponseStatus(HttpStatus.CREATED)
    public void add(@PathVariable Long laptopId) {
        wishlistService.add(currentUser.require(), laptopId);
    }

    @DeleteMapping("/{laptopId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long laptopId) {
        wishlistService.remove(currentUser.require(), laptopId);
    }
}
