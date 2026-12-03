package com.lapx.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Typed binding for the {@code lapx.*} block in application.yml. */
@ConfigurationProperties(prefix = "lapx")
public record LapxProperties(Jwt jwt, Cors cors, Data data, Crawler crawler, Pagination pagination) {

    public record Jwt(String secret, long expirationMs) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Data(String csvPath, boolean loadOnStartup) {}

    public record Crawler(String userAgent, int maxPages, long delayMs) {}

    public record Pagination(int defaultSize, int maxSize) {}
}
