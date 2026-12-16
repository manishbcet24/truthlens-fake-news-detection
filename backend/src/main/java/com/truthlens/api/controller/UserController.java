package com.truthlens.api.controller;

import com.truthlens.api.dto.UserDtos.PasswordChangeRequest;
import com.truthlens.api.dto.UserDtos.ProfileResponse;
import com.truthlens.api.dto.UserDtos.ProfileUpdateRequest;
import com.truthlens.api.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {
    private final ProfileService service;

    public UserController(ProfileService service) { this.service = service; }

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal Jwt jwt) {
        return service.get(Long.parseLong(jwt.getSubject()));
    }

    @PatchMapping
    public ProfileResponse update(@AuthenticationPrincipal Jwt jwt,
                                  @Valid @RequestBody ProfileUpdateRequest request) {
        return service.update(Long.parseLong(jwt.getSubject()), request);
    }

    @PostMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(@AuthenticationPrincipal Jwt jwt,
                                                              @Valid @RequestBody PasswordChangeRequest request) {
        service.changePassword(Long.parseLong(jwt.getSubject()), request);
        return ResponseEntity.ok(Map.of("message", "Password changed. Sign in again on your other sessions."));
    }
}
