package com.truthlens.api.config;

import com.truthlens.api.entity.RoleEntity;
import com.truthlens.api.entity.UserEntity;
import com.truthlens.api.repository.RoleRepository;
import com.truthlens.api.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Creates or elevates an administrator only when explicit bootstrap credentials are configured. */
@Component
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    public AdminBootstrap(UserRepository users, RoleRepository roles, PasswordEncoder passwords,
                          @Value("${truthlens.bootstrap-admin.email:}") String email,
                          @Value("${truthlens.bootstrap-admin.password:}") String password) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.email = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        this.password = password == null ? "" : password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) return;
        if (email.isBlank() || !email.contains("@") || password.getBytes(StandardCharsets.UTF_8).length < 12
            || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configure both a valid bootstrap admin email and a 12–72 byte password, or leave both blank.");
        }
        RoleEntity adminRole = roles.findByName("ADMIN")
            .orElseThrow(() -> new IllegalStateException("Required ADMIN role is missing."));
        UserEntity admin = users.findByEmailIgnoreCase(email).orElseGet(() ->
            new UserEntity("TruthLens Administrator", email, passwords.encode(password)));
        admin.addRole(adminRole);
        users.save(admin);
    }
}
