package com.example.project.helpers;

import com.example.project.dto.ChatDTO;
import com.example.project.dto.ChatMessageDTO;
import com.example.project.dto.SubscriptionInfoDTO;
import com.example.project.dto.UserResponseDTO;
import com.example.project.exceptions.NotFoundUserByIdException;
import com.example.project.exceptions.RoleIsNotExistingException;
import com.example.project.exceptions.UserIsNotActiveException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class ValidatorServiceImpl {
    private final HasAnyRoleCheckerService hasAnyRoleCheckerService;

    public void validateChatRequest(ChatDTO request) {
        if (request == null) {
            log.error("ChatDTO request is null");
            throw new IllegalArgumentException("Chat request cannot be null");
        }
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            log.error("ChatDTO title is null or blank");
            throw new IllegalArgumentException("Chat title cannot be empty");
        }
        if (request.getTitle().length() > 255) {
            log.error("ChatDTO title exceeds 255 characters");
            throw new IllegalArgumentException("Chat title cannot exceed 255 characters");
        }
    }

    public void validateChatMessageRequest(ChatMessageDTO request) {
        if (request == null) {
            log.error("ChatMessageDTO request is null");
            throw new IllegalArgumentException("Request cannot be null");
        }
        if (request.getChatId() == null) {
            log.error("ChatMessageDTO ID is null");
            throw new IllegalArgumentException("Chat ID is required");
        }
        if (request.getMessage() == null || request.getMessage().isBlank()) {
            log.error("ChatMessageDTO message is null or blank");
            throw new IllegalArgumentException("Message cannot be empty");
        }
    }

    public void validateChatCreationPermissions(UserResponseDTO currentUser) {
        if (currentUser.getId() == null || currentUser.getId().isBlank()) {
            log.error("Current user ID is null or blank");
            throw new NotFoundUserByIdException("Пользователь не найден");
        }

        if (!hasAnyRoleCheckerService.hasAnyRole("USER", "ADMIN")) {
            log.error("User does not have required role. userId={}", currentUser.getId());
            throw new RoleIsNotExistingException("Недостаточно прав для создания чата");
        }
    }

    public void validateUserSubscription(SubscriptionInfoDTO subscriptionInfo) {
        if (subscriptionInfo == null || Boolean.FALSE.equals(subscriptionInfo.getActive())) {
            log.error("User is not active or subscription info is missing");
            throw new UserIsNotActiveException("User is not active");
        }
    }
}