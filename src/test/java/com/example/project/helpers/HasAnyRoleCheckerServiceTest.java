package com.example.project.helpers;


import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HasAnyRoleCheckerServiceTest {

    @InjectMocks
    private HasAnyRoleCheckerService hasAnyRoleCheckerService;

    private MockedStatic<SecurityContextHolder> mockedSecurityContext;

    @BeforeEach
    void setUp() {
        mockedSecurityContext = mockStatic(SecurityContextHolder.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityContext.close();
    }

    @Test
    void hasAnyRole_shouldReturnTrue_whenUserHasOneOfRequiredRoles() {
        SecurityContext context = mock(SecurityContext.class);
        Authentication auth = mock(Authentication.class);
        Collection<? extends GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_USER"));

        mockedSecurityContext.when(SecurityContextHolder::getContext).thenReturn(context);
        when(context.getAuthentication()).thenReturn(auth);
        doReturn(authorities).when(auth).getAuthorities();

        boolean result = hasAnyRoleCheckerService.hasAnyRole("ADMIN", "USER");

        assertTrue(result);
    }

    @Test
    void hasAnyRole_shouldReturnFalse_whenNoAuthentication() {
        SecurityContext context = mock(SecurityContext.class);
        mockedSecurityContext.when(SecurityContextHolder::getContext).thenReturn(context);
        when(context.getAuthentication()).thenReturn(null);

        boolean result = hasAnyRoleCheckerService.hasAnyRole("USER");

        assertFalse(result);
    }

    @Test
    void hasAnyRole_shouldReturnFalse_whenRoleDoesNotMatch() {
        SecurityContext context = mock(SecurityContext.class);
        Authentication auth = mock(Authentication.class);
        Collection<? extends GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_GUEST"));

        mockedSecurityContext.when(SecurityContextHolder::getContext).thenReturn(context);
        when(context.getAuthentication()).thenReturn(auth);
        doReturn(authorities).when(auth).getAuthorities();

        boolean result = hasAnyRoleCheckerService.hasAnyRole("ADMIN");

        assertFalse(result);
    }
}
