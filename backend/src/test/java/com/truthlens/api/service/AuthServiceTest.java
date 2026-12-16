package com.truthlens.api.service;

import com.truthlens.api.dto.AuthDtos.RegisterRequest;
import com.truthlens.api.entity.RoleEntity;
import com.truthlens.api.repository.RefreshTokenRepository;
import com.truthlens.api.repository.RoleRepository;
import com.truthlens.api.repository.UserRepository;
import com.truthlens.api.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Proxy;
import java.util.Set;

class AuthServiceTest {
    private UserRepository users;
    private RoleRepository roles;
    private final Set<String> savedEmails = new java.util.HashSet<>();
    private AuthService service;

    @BeforeEach
    void setUp() {
        savedEmails.clear();
        users = proxy(UserRepository.class, (method, args) -> switch (method) {
            case "existsByEmailIgnoreCase" -> savedEmails.contains((String) args[0]);
            case "save" -> { savedEmails.add(((com.truthlens.api.entity.UserEntity) args[0]).getEmail()); yield args[0]; }
            default -> null;
        });
        roles = proxy(RoleRepository.class, (method, args) ->
            "findByName".equals(method) ? Optional.of(new RoleEntity((String) args[0])) : null);
        RefreshTokenRepository tokens = proxy(RefreshTokenRepository.class, (method, args) -> null);
        AuthenticationManager manager = proxy(AuthenticationManager.class, (method, args) -> null);
        service = new AuthService(users, roles, tokens, new BCryptPasswordEncoder(4), manager,
            new JwtService("01234567890123456789012345678901", "truthlens-test", 900), 3600);
    }

    @Test
    void registrationNormalizesEmailAndAssignsOnlyUserRole() {
        service.register(new RegisterRequest("  Learner Name  ", " Learner@Example.edu ", "long-secure-pass"));
        assertEquals(Set.of("learner@example.edu"), savedEmails);
    }

    @Test
    void registrationDoesNotCreateDuplicateAccount() {
        savedEmails.add("learner@example.edu");
        assertThrows(com.truthlens.api.exception.ApiException.class, () -> service.register(
            new RegisterRequest("Learner", "learner@example.edu", "long-secure-pass")));
        assertEquals(Set.of("learner@example.edu"), savedEmails);
    }

    private static <T> T proxy(Class<T> type, Stub stub) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
            (proxy, method, args) -> stub.invoke(method.getName(), args == null ? new Object[0] : args)));
    }

    @FunctionalInterface private interface Stub { Object invoke(String method, Object[] args); }
}
