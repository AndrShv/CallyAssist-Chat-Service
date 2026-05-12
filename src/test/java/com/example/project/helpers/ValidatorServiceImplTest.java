package com.example.project.helpers;


import com.example.project.dto.ChatDTO;
import com.example.project.dto.ChatMessageDTO;
import com.example.project.dto.SubscriptionInfoDTO;
import com.example.project.dto.UserResponseDTO;
import com.example.project.exceptions.NotFoundUserByIdException;
import com.example.project.exceptions.RoleIsNotExistingException;
import com.example.project.exceptions.UserIsNotActiveException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ValidatorServiceImplTest {

    @Mock
    private HasAnyRoleCheckerService hasAnyRoleCheckerService;

    @InjectMocks
    private ValidatorServiceImpl validatorService;

    @Test
    void validateChatRequest_shouldThrowException_whenTitleTooLong() {
        ChatDTO request = new ChatDTO();
        request.setTitle("a".repeat(256));

        assertThrows(IllegalArgumentException.class, () -> validatorService.validateChatRequest(request));
    }

    @Test
    void validateChatMessageRequest_shouldThrowException_whenMessageIsBlank() {
        ChatMessageDTO request = new ChatMessageDTO();
        request.setChatId(java.util.UUID.randomUUID());
        request.setMessage("  ");

        assertThrows(IllegalArgumentException.class, () -> validatorService.validateChatMessageRequest(request));
    }

    @Test
    void validateChatCreationPermissions_shouldThrowNotFound_whenUserIdIsBlank() {
        UserResponseDTO user = new UserResponseDTO();
        user.setId("");

        assertThrows(NotFoundUserByIdException.class, () -> validatorService.validateChatCreationPermissions(user));
    }

    @Test
    void validateChatCreationPermissions_shouldThrowRoleException_whenUserHasNoRoles() {
        UserResponseDTO user = new UserResponseDTO();
        user.setId("valid-id");
        when(hasAnyRoleCheckerService.hasAnyRole("USER", "ADMIN")).thenReturn(false);

        assertThrows(RoleIsNotExistingException.class, () -> validatorService.validateChatCreationPermissions(user));
    }

    @Test
    void validateUserSubscription_shouldThrowException_whenSubscriptionNull() {
        assertThrows(UserIsNotActiveException.class, () -> validatorService.validateUserSubscription(null));
    }

    @Test
    void validateUserSubscription_shouldPass_whenSubscriptionIsActive() {
        SubscriptionInfoDTO info = new SubscriptionInfoDTO();
        info.setActive(true);

        assertDoesNotThrow(() -> validatorService.validateUserSubscription(info));
    }
}
