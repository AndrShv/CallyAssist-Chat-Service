package com.example.project.helpers;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
@Slf4j
public class HasAnyRoleCheckerService {
    public boolean hasAnyRole(String... roles) {
        log.info("Checking roles: {}", Arrays.toString(roles));
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || auth.getAuthorities() == null) {
            log.error("No authentication found");
            return false;
        }

        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority ->
                        Arrays.stream(roles)
                                .map(role -> "ROLE_" + role)
                                .anyMatch(authority::equals)
                );
    }

}
