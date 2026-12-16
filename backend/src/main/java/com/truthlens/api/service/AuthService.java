package com.truthlens.api.service;

import com.truthlens.api.dto.AuthDtos.AuthResponse;
import com.truthlens.api.dto.AuthDtos.LoginRequest;
import com.truthlens.api.dto.AuthDtos.RegisterRequest;
import com.truthlens.api.dto.AuthDtos.UserView;
import com.truthlens.api.entity.RefreshTokenEntity;
import com.truthlens.api.entity.RoleEntity;
import com.truthlens.api.entity.UserEntity;
import com.truthlens.api.exception.ApiException;
import com.truthlens.api.repository.RefreshTokenRepository;
import com.truthlens.api.repository.RoleRepository;
import com.truthlens.api.repository.UserRepository;
import com.truthlens.api.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final long refreshTtlSeconds;

    public AuthService(UserRepository users, RoleRepository roles, RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       @Value("${truthlens.jwt.refresh-ttl-seconds:1209600}") long refreshTtlSeconds) {
        this.users = users;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_IN_USE", "An account with this email already exists.");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_LONG", "Password exceeds the supported byte length.");
        }
        RoleEntity role = roles.findByName("USER")
            .orElseThrow(() -> new IllegalStateException("Required USER role is missing."));
        UserEntity user = new UserEntity(request.fullName().trim(), email, passwordEncoder.encode(request.password()));
        user.addRole(role);
        users.save(user);
    }

    @Transactional
    public SessionTokens login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        try {
            Authentication result = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
            if (!result.isAuthenticated()) throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Email or password is incorrect.");
        } catch (AuthenticationException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Email or password is incorrect.");
        }
        UserEntity user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Email or password is incorrect."));
        return createSession(user, UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public SessionTokens refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session is expired. Please sign in again.");
        }
        RefreshTokenEntity current = refreshTokens.findByTokenHash(hash(rawRefreshToken))
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session is expired. Please sign in again."));
        if (current.getRevokedAt() != null) {
            refreshTokens.revokeFamily(current.getFamilyId(), Instant.now());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED", "Session is expired. Please sign in again.");
        }
        if (!current.getExpiresAt().isAfter(Instant.now()) || !current.getUser().isEnabled()) {
            refreshTokens.revokeFamily(current.getFamilyId(), Instant.now());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session is expired. Please sign in again.");
        }
        current.revoke(Instant.now());
        return createSession(current.getUser(), current.getFamilyId());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokens.revokeToken(hash(rawRefreshToken), Instant.now());
        }
    }

    public String newCsrfToken() { return randomToken(); }

    private SessionTokens createSession(UserEntity user, String familyId) {
        String rawRefreshToken = randomToken();
        String csrfToken = randomToken();
        Instant refreshExpiry = Instant.now().plusSeconds(refreshTtlSeconds);
        refreshTokens.save(new RefreshTokenEntity(user, hash(rawRefreshToken), familyId, refreshExpiry));
        Set<String> roleNames = user.getRoles().stream().map(RoleEntity::getName).collect(java.util.stream.Collectors.toUnmodifiableSet());
        JwtService.IssuedToken access = jwtService.issue(user.getId(), roleNames);
        AuthResponse body = new AuthResponse(access.value(), "Bearer", access.expiresAt(), csrfToken,
            new UserView(user.getId(), user.getFullName(), user.getEmail(), roleNames));
        return new SessionTokens(body, rawRefreshToken, csrfToken, refreshExpiry);
    }

    private static String randomToken() {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }

    private static String normalizeEmail(String email) { return email.trim().toLowerCase(java.util.Locale.ROOT); }

    public record SessionTokens(AuthResponse body, String refreshToken, String csrfToken, Instant refreshExpiresAt) {}
}
