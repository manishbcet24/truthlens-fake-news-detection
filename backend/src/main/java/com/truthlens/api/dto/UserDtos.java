package com.truthlens.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;

public final class UserDtos {
    private UserDtos() {}

    public record ProfileUpdateRequest(@NotBlank @Size(max = 120) String fullName,
                                       @NotBlank @Email @Size(max = 254) String email) {}
    public record PasswordChangeRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = 12, max = 72) String newPassword) {}
    public record ProfileResponse(Long id, String fullName, String email,
                                  Set<String> roles, Instant createdAt, Instant updatedAt) {}
}
