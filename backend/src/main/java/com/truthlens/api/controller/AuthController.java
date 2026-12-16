package com.truthlens.api.controller;

import com.truthlens.api.dto.AuthDtos.AuthResponse;
import com.truthlens.api.dto.AuthDtos.LoginRequest;
import com.truthlens.api.dto.AuthDtos.RegisterRequest;
import com.truthlens.api.exception.ApiException;
import com.truthlens.api.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String REFRESH_COOKIE = "truthlens_refresh";
    private static final String CSRF_COOKIE = "truthlens_csrf";
    private final AuthService authService;
    private final boolean secureCookies;
    private final String sameSite;
    private final long refreshTtlSeconds;

    public AuthController(AuthService authService,
                          @Value("${truthlens.cookies.secure:false}") boolean secureCookies,
                          @Value("${truthlens.cookies.same-site:Lax}") String sameSite,
                          @Value("${truthlens.jwt.refresh-ttl-seconds:1209600}") long refreshTtlSeconds) {
        this.authService = authService;
        this.secureCookies = secureCookies;
        this.sameSite = sameSite;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Account created. You can now sign in."));
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(HttpServletResponse response) {
        String token = authService.newCsrfToken();
        response.addHeader("Set-Cookie", ResponseCookie.from(CSRF_COOKIE, token)
            .httpOnly(false).secure(secureCookies).sameSite(sameSite).path("/api/v1/auth")
            .maxAge(Duration.ofSeconds(refreshTtlSeconds)).build().toString());
        return Map.of("csrfToken", token);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthService.SessionTokens session = authService.login(request);
        writeCookies(response, session.refreshToken(), session.csrfToken(), Duration.ofSeconds(refreshTtlSeconds));
        return session.body();
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(
        @CookieValue(value = REFRESH_COOKIE, required = false) String refreshToken,
        @CookieValue(value = CSRF_COOKIE, required = false) String csrfCookie,
        @RequestHeader(value = "X-CSRF-Token", required = false) String csrfHeader,
        HttpServletResponse response) {
        verifyCsrf(csrfCookie, csrfHeader);
        AuthService.SessionTokens session = authService.refresh(refreshToken);
        writeCookies(response, session.refreshToken(), session.csrfToken(), Duration.ofSeconds(refreshTtlSeconds));
        return session.body();
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
        @CookieValue(value = REFRESH_COOKIE, required = false) String refreshToken,
        @CookieValue(value = CSRF_COOKIE, required = false) String csrfCookie,
        @RequestHeader(value = "X-CSRF-Token", required = false) String csrfHeader,
        HttpServletResponse response) {
        if (refreshToken != null) verifyCsrf(csrfCookie, csrfHeader);
        authService.logout(refreshToken);
        clearCookie(response, REFRESH_COOKIE, true);
        clearCookie(response, CSRF_COOKIE, false);
        return ResponseEntity.ok(Map.of("message", "Signed out."));
    }

    private void writeCookies(HttpServletResponse response, String refreshToken, String csrfToken, Duration maxAge) {
        response.addHeader("Set-Cookie", ResponseCookie.from(REFRESH_COOKIE, refreshToken)
            .httpOnly(true).secure(secureCookies).sameSite(sameSite).path("/api/v1/auth").maxAge(maxAge).build().toString());
        response.addHeader("Set-Cookie", ResponseCookie.from(CSRF_COOKIE, csrfToken)
            .httpOnly(false).secure(secureCookies).sameSite(sameSite).path("/api/v1/auth").maxAge(maxAge).build().toString());
    }

    private void clearCookie(HttpServletResponse response, String name, boolean httpOnly) {
        response.addHeader("Set-Cookie", ResponseCookie.from(name, "")
            .httpOnly(httpOnly).secure(secureCookies).sameSite(sameSite).path("/api/v1/auth").maxAge(Duration.ZERO).build().toString());
    }

    private static void verifyCsrf(String cookie, String header) {
        if (cookie == null || header == null || !MessageDigest.isEqual(
            cookie.getBytes(StandardCharsets.UTF_8), header.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CSRF_VALIDATION_FAILED", "The session request could not be validated.");
        }
    }
}
