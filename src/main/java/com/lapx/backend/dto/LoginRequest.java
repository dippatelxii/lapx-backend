package com.lapx.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** What the frontend sends to POST /api/auth/login. */
public record LoginRequest(
        @NotBlank(message = "Email is required.") String email,
        @NotBlank(message = "Password is required.") String password
) {}
