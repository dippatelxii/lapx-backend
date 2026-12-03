package com.lapx.backend.service;

import com.lapx.backend.dto.AuthResponse;
import com.lapx.backend.dto.LoginRequest;
import com.lapx.backend.dto.RegisterRequest;
import com.lapx.backend.exception.AuthException;
import com.lapx.backend.model.User;
import com.lapx.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/** The login logic: create accounts and check email + password. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new AuthException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        // BCrypt turns the password into a one-way hash (with a random salt) before saving.
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);

        return new AuthResponse(saved.getId(), saved.getFullName(), saved.getEmail(), "Account created.");
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());
        User user = userRepository.findByEmail(email)
                .orElseThrow(AuthService::invalidCredentials);

        // matches() hashes the typed password and compares it to the stored hash.
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        return new AuthResponse(user.getId(), user.getFullName(), user.getEmail(), "Login successful.");
    }

    // Same message for "no such email" and "wrong password", so attackers can't tell which emails exist.
    private static AuthException invalidCredentials() {
        return new AuthException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
