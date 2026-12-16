package com.truthlens.api.service;

import com.truthlens.api.dto.UserDtos.PasswordChangeRequest;
import com.truthlens.api.dto.UserDtos.ProfileResponse;
import com.truthlens.api.dto.UserDtos.ProfileUpdateRequest;
import com.truthlens.api.entity.UserEntity;
import com.truthlens.api.exception.ApiException;
import com.truthlens.api.repository.RefreshTokenRepository;
import com.truthlens.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@Service
public class ProfileService {
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(UserRepository users, RefreshTokenRepository refreshTokens,
                          PasswordEncoder passwordEncoder) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(Long userId) { return toResponse(requireUser(userId)); }

    @Transactional
    public ProfileResponse update(Long userId, ProfileUpdateRequest request) {
        UserEntity user = requireUser(userId);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (!email.equalsIgnoreCase(user.getEmail()) && users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_IN_USE", "An account with this email already exists.");
        }
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setUpdatedAt(Instant.now());
        return toResponse(user);
    }

    @Transactional
    public void changePassword(Long userId, PasswordChangeRequest request) {
        UserEntity user = requireUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CURRENT_PASSWORD_INVALID", "Current password is incorrect.");
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_LONG", "Password exceeds the supported byte length.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokens.findByUser_IdAndRevokedAtIsNull(userId).forEach(token -> token.revoke(Instant.now()));
    }

    private UserEntity requireUser(Long userId) {
        return users.findById(userId).filter(UserEntity::isEnabled)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found."));
    }

    private ProfileResponse toResponse(UserEntity user) {
        return new ProfileResponse(user.getId(), user.getFullName(), user.getEmail(),
            user.getRoles().stream().map(role -> role.getName()).collect(java.util.stream.Collectors.toUnmodifiableSet()),
            user.getCreatedAt(), user.getUpdatedAt());
    }
}
