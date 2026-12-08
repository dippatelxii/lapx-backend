package com.lapx.config;

import com.lapx.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/** HTTP security (JWT filter, CORS, which endpoints are public). Only loaded when the web server runs. */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final LapxProperties properties;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Missing/invalid token -> 401 (frontend redirects to /login), not the default 403,
            // with the same JSON body as every other error (ApiError)
            .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) -> {
                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"status\":401,\"message\":\"Please log in to continue.\",\"fieldErrors\":null,\"timestamp\":\""
                        + java.time.LocalDateTime.now() + "\"}");
            }))
            .authorizeHttpRequests(auth -> auth
                // Public: auth, browsing, searching, comparing
                .requestMatchers("/api/auth/**").permitAll()
                // Spring's error page must stay public, otherwise every error a logged-out user hits
                // (400/404/500) is replaced by a misleading empty 401
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/laptops/**", "/api/search/**", "/api/compare/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/search/patterns").permitAll()
                // Everything user-specific needs a JWT
                .requestMatchers("/api/wishlist/**", "/api/history/**", "/api/recently-viewed/**").authenticated()
                .requestMatchers("/api/admin/**").authenticated()
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.cors().allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
