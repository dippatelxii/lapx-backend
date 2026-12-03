package com.lapx.security;

import com.lapx.entity.User;
import com.lapx.exception.ResourceNotFoundException;
import com.lapx.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Helper to resolve the logged-in {@link User} from the SecurityContext. */
@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final UserRepository userRepository;

    public Optional<User> get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }
        return userRepository.findByEmail(auth.getName());
    }

    public User require() {
        return get().orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
