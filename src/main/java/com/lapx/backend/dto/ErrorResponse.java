package com.lapx.backend.dto;

/** Error body the frontend reads; it shows "message" to the user. */
public record ErrorResponse(int status, String message) {}
