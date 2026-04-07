package com.example.project.entity;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;


public record AuthenticatedUser(
        UUID id,
        String email,
        List<String> roles
) {

    public static AuthenticatedUser from(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("Пользователь не аутентифицирован");
        }

        UUID id = UUID.fromString(authentication.getPrincipal().toString());
        String email = authentication.getName();

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return new AuthenticatedUser(id, email, roles);
    }

    public boolean isAdmin() {
        return roles.contains("ROLE_ADMIN");
    }


    public boolean hasRole(String role) {
        return roles.contains("ROLE_" + role.toUpperCase())
                || roles.contains(role);
    }
}
