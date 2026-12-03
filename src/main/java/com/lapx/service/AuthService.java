package com.lapx.service;

import com.lapx.dto.request.LoginRequest;
import com.lapx.dto.request.RegisterRequest;
import com.lapx.dto.response.AuthResponse;
import com.lapx.entity.User;
import com.lapx.exception.BadRequestException;
import com.lapx.repository.UserRepository;
import com.lapx.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest req) {
        String email = req.email().toLowerCase(Locale.ROOT).trim();
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email is already registered");
        }
        userRepository.save(User.builder().email(email).passwordHash(passwordEncoder.encode(req.password())).build());
        return new AuthResponse(jwtService.generateToken(email), email);
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().toLowerCase(Locale.ROOT).trim();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.password()));
        return new AuthResponse(jwtService.generateToken(email), email);
    }
}
