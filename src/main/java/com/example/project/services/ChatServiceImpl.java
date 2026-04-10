package com.example.project.services;

import com.example.project.clients.AuthClient;
import com.example.project.dto.ChatDTO;
import com.example.project.dto.SubscriptionInfoDTO;
import com.example.project.dto.UserResponseDTO;
import com.example.project.entity.Chat;
import com.example.project.exceptions.*;
import com.example.project.interfaces.ChatService;
import com.example.project.mappers.ChatMapper;
import com.example.project.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.channels.IllegalChannelGroupException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final AuthClient authClient;
    private final ChatRepository chatRepository;

    @Override
    @Transactional
    public ChatDTO createChat(ChatDTO request) {
        log.debug("Creating chat: {}", request);
        validateChatRequest(request);

        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        UUID userId = parseUserId(currentUser.getId());
        log.info("Creating chat with userId {}", userId);

        SubscriptionInfoDTO subscriptionInfo = authClient.getSubscriptionInfo(userId);
        validateUserSubscription(subscriptionInfo);

        LocalDateTime now = LocalDateTime.now();

        Chat chat = Chat.builder()
                .title(request.getTitle())
                .userId(userId)
                .subscriptionPlan(subscriptionInfo.getSubscriptionPlan())
                .circumstances(request.getCircumstances())
                .createdAt(now)
                .updatedAt(now)
                .isArchived(false)
                .build();

        Chat savedChat = chatRepository.save(chat);

        log.info("Chat created successfully. chatId={}, userId={}", savedChat.getId(), currentUser.getId());

        return ChatMapper.toDTO(savedChat);
    }

    @Override
    @Transactional
    public ChatDTO updateChat(ChatDTO chatDTO) {
        log.debug("Updating chat: {}", chatDTO);
        validateChatRequest(chatDTO);

        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        Chat existingChat = getOwnedOrAdminChat(chatDTO.getId(), currentUser);
        log.info("Updating chat with userId {}", currentUser.getId());

        SubscriptionInfoDTO subscriptionInfo = authClient.getSubscriptionInfo(parseUserId(currentUser.getId()));
        validateUserSubscription(subscriptionInfo);

        existingChat.setTitle(chatDTO.getTitle());
        existingChat.setSubscriptionPlan(subscriptionInfo.getSubscriptionPlan());
        existingChat.setCircumstances(chatDTO.getCircumstances());
        existingChat.setArchived(chatDTO.isArchived());
        existingChat.setUpdatedAt(LocalDateTime.now());

        Chat updatedChat = chatRepository.save(existingChat);

        log.info("Chat updated successfully. chatId={}, userId={}", updatedChat.getId(), currentUser.getId());

        return ChatMapper.toDTO(updatedChat);
    }

    @Override
    @Transactional
    public void deleteChat(UUID chatId) {
        log.debug("Deleting chat: {}", chatId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);
        log.info("Deleting chat with id {} by userId {}", chatId, currentUser.getId());

        Chat existingChat = getOwnedOrAdminChat(chatId, currentUser);

        chatRepository.delete(existingChat);

        log.info("Chat deleted successfully. chatId={}, userId={}", chatId, currentUser.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public ChatDTO getChatById(UUID chatId) {
        log.debug("Getting chat by id {}", chatId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        Chat existingChat = getOwnedOrAdminChat(chatId, currentUser);
        log.info("Getting chat with id {} by userId {}", chatId, currentUser.getId());
        if (existingChat.isArchived()) {
            log.warn("Chat is archived. chatId={}", chatId);
            throw new ChatIsArchivedException("Chat is archived");
        }

        return ChatMapper.toDTO(existingChat);
    }

    @Override
    @Transactional(readOnly = true)
    public ChatDTO getChatByUserId(UUID userId) {
        log.debug("Getting chat by userId {}", userId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        UUID currentUserId = parseUserId(currentUser.getId());
        log.info("Getting chat by id {} by userId {}", userId, currentUserId);

        if (!currentUserId.equals(userId) && !hasAnyRole("ADMIN")) {
            log.error("Unauthorized access to chats by userId={}", userId);
            throw new UnauthorizedException("Authorities are not permitted");
        }

        Chat chat = chatRepository.findByUserId(userId)
                .orElseThrow(() -> {
                    log.error("Chat not found for userId={}", userId);
                    return new ChatNotFoundByUserIdException("Chat has not been found");
                });

        if (chat.isArchived()) {
            log.warn("Chat is archived. chatId={}", chat.getId());
            throw new ChatIsArchivedException("Chat is archived");
        }
        log.info("Chat found successfully. chatId={}", chat.getId());
        return ChatMapper.toDTO(chat);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatDTO> getAllChatsByUserId(UUID userId) {
        log.debug("Getting all chats by userId {}", userId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        UUID currentUserId = parseUserId(currentUser.getId());
        log.info("Getting all chats by userId {}", userId);

        if (!currentUserId.equals(userId) && !hasAnyRole("ADMIN")) {
            log.error("Unauthorized access to all chats by userId={}", userId);
            throw new UnauthorizedException("Authorities are not permitted");
        }

        List<Chat> chats = chatRepository.findAllByUserId(userId);
        log.info("Found {} chats by userId {}", chats.size(), userId);
        return chats.stream()
                .filter(chat -> !chat.isArchived())
                .map(ChatMapper::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public ChatDTO archiveChat(UUID chatId) {
        log.debug("Archiving chat with id {}", chatId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        Chat chat = getOwnedOrAdminChat(chatId, currentUser);
        log.info("Archiving chat with id {} by userId {}", chatId, currentUser.getId());

        if (chat.isArchived()) {
            log.warn("Chat already archived. chatId={}", chatId);
            throw new ChatIsArchivedException("Chat is already archived");
        }

        chat.setArchived(true);
        chat.setUpdatedAt(LocalDateTime.now());

        Chat updatedChat = chatRepository.save(chat);

        log.info("Chat archived successfully. chatId={}", chatId);

        return ChatMapper.toDTO(updatedChat);
    }

    @Override
    @Transactional
    public ChatDTO unarchiveChat(UUID chatId) {
        log.debug("Unarchiving chat with id {}", chatId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        Chat chat = getOwnedOrAdminChat(chatId, currentUser);
        log.info("Unarchiving chat with id {} by userId {}", chatId, currentUser.getId());

        if (!chat.isArchived()) {
            log.warn("Chat is not archived. chatId={}", chatId);
        }

        chat.setArchived(false);
        chat.setUpdatedAt(LocalDateTime.now());

        Chat updatedChat = chatRepository.save(chat);

        log.info("Chat unarchived successfully. chatId={}", chatId);

        return ChatMapper.toDTO(updatedChat);
    }

    @Override
    @Transactional(readOnly = true)
    public String getSubscriptionPlan(UUID chatId) {
        log.debug("Getting subscription plan for chat with id {}", chatId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        Chat chat = getOwnedOrAdminChat(chatId, currentUser);
        log.info("Getting subscription plan for chat with id {} by userId {}", chatId, currentUser.getId());
        return chat.getSubscriptionPlan().name();
    }

    @Override
    @Transactional(readOnly = true)
    public String getChatCircumstances(UUID chatId) {
        log.debug("Getting chat circumstances for chat with id {}", chatId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        Chat chat = getOwnedOrAdminChat(chatId, currentUser);
        log.info("Getting chat circumstances for chat with id {} by userId {}", chatId, currentUser.getId());

        return chat.getCircumstances().name();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatDTO> getAllArchivedChatsByUserId(UUID userId) {
        log.debug("Getting all archived chats by userId {}", userId);
        UserResponseDTO currentUser = getAuthenticatedUser();
        validateChatCreationPermissions(currentUser);

        UUID currentUserId = parseUserId(currentUser.getId());
        log.info("Getting all archived chats by userId {}", userId);

        if (!currentUserId.equals(userId) && !hasAnyRole("ADMIN")) {
            log.error("Unauthorized access to archived chats by userId={}", userId);
            throw new UnauthorizedException("Authorities are not permitted");
        }

        log.info("Getting all archived chats by userId {}", userId);
        return chatRepository.findAllByUserIdAndIsArchivedTrue(userId)
                .stream()
                .map(ChatMapper::toDTO)
                .toList();
    }
    
    private UserResponseDTO getAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            log.error("Authentication is missing or invalid");
            throw new UnauthorizedException("JWT истёк");
        }

        UserResponseDTO currentUser = authClient.getCurrentUser();

        if (currentUser == null || currentUser.getId() == null || currentUser.getId().isBlank()) {
            log.error("Authenticated user not found in Auth Service");
            throw new UnauthorizedException("Пользователь не найден");
        }

        return currentUser;
    }

    private void validateChatCreationPermissions(UserResponseDTO currentUser) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String token = (auth != null) ? (String) auth.getCredentials() : null;

        if (token == null || token.isBlank()) {
            log.error("Current user token is null or blank in SecurityContext");
            throw new UnauthorizedException("JWT missing or expired");
        }

        if (currentUser.getId() == null || currentUser.getId().isBlank()) {
            log.error("Current user ID is null or blank");
            throw new NotFoundUserByIdException("Пользователь не найден");
        }

        if (!hasAnyRole("USER", "ADMIN")) {
            log.error("User does not have required role. userId={}", currentUser.getId());
            throw new RoleIsNotExistingException("Недостаточно прав для создания чата");
        }
    }

    private boolean hasAnyRole(String... roles) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities() == null) {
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

    private UUID parseUserId(String userId) {
        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException e) {
            log.error("Invalid user ID format: {}", userId);
            throw new UnauthorizedException("Некорректный идентификатор пользователя");
        }
    }

    private void validateChatRequest(ChatDTO request) {
        if (request == null) {
            throw new IllegalArgumentException("Chat request cannot be null");
        }

        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Название чата не может быть пустым");
        }

        if (request.getTitle().length() > 255) {
            throw new IllegalArgumentException("Название чата слишком длинное");
        }
    }

    private void validateUserSubscription(SubscriptionInfoDTO subscriptionInfo) {
        if (subscriptionInfo == null || Boolean.FALSE.equals(subscriptionInfo.getActive())) {
            log.error("User is not active or subscription info is missing");
            throw new UserIsNotActiveException("User is not active");
        }
    }

    private Chat getOwnedOrAdminChat(UUID chatId, UserResponseDTO currentUser) {
        Chat existingChat = chatRepository.findById(chatId)
                .orElseThrow(() -> {
                    log.error("Chat with id {} not found", chatId);
                    return new ChatNotFoundExceptions("Chat has not been found");
                });

        boolean isOwner = existingChat.getUserId().toString().equals(currentUser.getId());
        boolean isAdmin = hasAnyRole("ADMIN");

        if (!isOwner && !isAdmin) {
            log.error("User with id {} is not allowed to access chat {}", currentUser.getId(), chatId);
            throw new UnauthorizedException("Authorities are not permitted");
        }

        return existingChat;
    }
}