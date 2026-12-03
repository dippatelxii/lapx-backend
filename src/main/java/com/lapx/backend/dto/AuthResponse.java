package com.lapx.backend.dto;

/** What the backend sends back after a successful register or login. Never includes the password. */
public record AuthResponse(Long id, String fullName, String email, String message) {}
