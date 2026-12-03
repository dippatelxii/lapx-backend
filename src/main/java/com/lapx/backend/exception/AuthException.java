package com.lapx.backend.exception;

import org.springframework.http.HttpStatus;

/** Thrown for login/register problems, e.g. wrong password or email already used. */
public class AuthException extends RuntimeException {
    private final HttpStatus status;

    public AuthException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
