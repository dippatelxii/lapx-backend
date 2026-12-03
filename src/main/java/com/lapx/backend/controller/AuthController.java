package com.lapx.backend.controller;

import com.lapx.backend.dto.AuthResponse;
import com.lapx.backend.dto.LoginRequest;
import com.lapx.backend.dto.RegisterRequest;
import com.lapx.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * The login API the React app calls.
 *   POST /api/auth/register  { fullName, email, password }
 *   POST /api/auth/login     { email, password }
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
