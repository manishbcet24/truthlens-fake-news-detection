package com.truthlens.api.service;

import com.truthlens.api.entity.UserEntity;
import com.truthlens.api.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserRepository users;

    public UserDetailsServiceImpl(UserRepository users) { this.users = users; }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserEntity entity = users.findByEmailIgnoreCase(username)
            .orElseThrow(() -> new UsernameNotFoundException("Account not found."));
        return User.withUsername(entity.getEmail())
            .password(entity.getPasswordHash())
            .disabled(!entity.isEnabled())
            .authorities(entity.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                .toList())
            .build();
    }
}
