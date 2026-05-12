package com.example.project.helpers;

import com.example.project.clients.AuthClient;
import com.example.project.dto.UserResponseDTO;
import com.example.project.exceptions.JwtIsExpiredException;
import com.example.project.exceptions.UnauthorizedException;
import com.example.project.exceptions.UserNotFoundByIdException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationCheckerServiceImplTest {

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private AuthenticationCheckerServiceImpl authenticationCheckerService;

    private MockedStatic<SecurityContextHolder> mockedSecurityContext;
    private SecurityContext securityContext;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        mockedSecurityContext = mockStatic(SecurityContextHolder.class);
        securityContext = mock(SecurityContext.class);
        authentication = mock(Authentication.class);
        mockedSecurityContext.when(SecurityContextHolder::getContext).thenReturn(securityContext);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityContext.close();
    }

    @Test
    void getAuthenticatedUser_shouldReturnUser_whenSuccessful() {
        UserResponseDTO user = new UserResponseDTO();
        user.setId("user-123");

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authClient.getCurrentUser()).thenReturn(user);

        UserResponseDTO result = authenticationCheckerService.getAuthenticatedUser();

        assertNotNull(result);
        assertEquals("user-123", result.getId());
    }

    @Test
    void getAuthenticatedUser_shouldThrowJwtExpired_whenAuthIsNull() {
        when(securityContext.getAuthentication()).thenReturn(null);

        assertThrows(JwtIsExpiredException.class, () -> authenticationCheckerService.getAuthenticatedUser());
    }

    @Test
    void getAuthenticatedUser_shouldThrowUnauthorized_whenUserNotFoundInAuthClient() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authClient.getCurrentUser()).thenReturn(null);

        assertThrows(UnauthorizedException.class, () -> authenticationCheckerService.getAuthenticatedUser());
    }

    @Test
    void getAuthenticatedUser_shouldThrowUserNotFound_whenIdIsNull() {
        UserResponseDTO userWithNoId = new UserResponseDTO();

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authClient.getCurrentUser()).thenReturn(userWithNoId);

        assertThrows(UserNotFoundByIdException.class, () -> authenticationCheckerService.getAuthenticatedUser());
    }
}