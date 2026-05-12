package com.example.project.services;

import com.example.project.clients.AuthClient;
import com.example.project.dto.ChatDTO;
import com.example.project.dto.SubscriptionInfoDTO;
import com.example.project.dto.UserResponseDTO;
import com.example.project.entity.Chat;
import com.example.project.exceptions.*;
import com.example.project.helpers.AuthenticationCheckerServiceImpl;
import com.example.project.helpers.HasAnyRoleCheckerService;
import com.example.project.helpers.ValidatorServiceImpl;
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

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final AuthClient authClient;
    private final ChatRepository chatRepository;
    private final ValidatorServiceImpl validatorServiceImpl;
    private final HasAnyRoleCheckerService hasAnyRoleCheckerService;
    private final AuthenticationCheckerServiceImpl authenticationCheckerService;

    @Override
    @Transactional
    public ChatDTO createChat(ChatDTO request) {
        log.debug("Creating chat: {}", request);
        validatorServiceImpl.validateChatRequest(request);
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

        UUID userId = parseUserId(currentUser.getId());
        log.info("Creating chat with userId {}", userId);

        SubscriptionInfoDTO subscriptionInfo = authClient.getSubscriptionInfo(userId);
        validatorServiceImpl.validateUserSubscription(subscriptionInfo);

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
        validatorServiceImpl.validateChatRequest(chatDTO);
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

        Chat existingChat = getOwnedOrAdminChat(chatDTO.getId(), currentUser);
        log.info("Updating chat with userId {}", currentUser.getId());

        SubscriptionInfoDTO subscriptionInfo =  authClient.getSubscriptionInfo(UUID.fromString(currentUser.getId()));
        validatorServiceImpl.validateUserSubscription(subscriptionInfo);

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
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);
        log.info("Deleting chat with id {} by userId {}", chatId, currentUser.getId());

        Chat existingChat = getOwnedOrAdminChat(chatId, currentUser);

        chatRepository.delete(existingChat);

        log.info("Chat deleted successfully. chatId={}, userId={}", chatId, currentUser.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public ChatDTO getChatById(UUID chatId) {
        log.debug("Getting chat by id {}", chatId);
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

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
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

        UUID currentUserId = parseUserId(currentUser.getId());
        log.info("Getting chat by id {} by userId {}", userId, currentUserId);

        if (!currentUserId.equals(userId) && !hasAnyRoleCheckerService.hasAnyRole("ADMIN")) {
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
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

        UUID currentUserId = parseUserId(currentUser.getId());
        log.info("Getting all chats by userId {}", userId);

        if (!currentUserId.equals(userId) && !hasAnyRoleCheckerService.hasAnyRole("ADMIN")) {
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
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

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
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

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
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

        Chat chat = getOwnedOrAdminChat(chatId, currentUser);
        log.info("Getting subscription plan for chat with id {} by userId {}", chatId, currentUser.getId());
        return chat.getSubscriptionPlan().name();
    }

    @Override
    @Transactional(readOnly = true)
    public String getChatCircumstances(UUID chatId) {
        log.debug("Getting chat circumstances for chat with id {}", chatId);
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

        Chat chat = getOwnedOrAdminChat(chatId, currentUser);
        log.info("Getting chat circumstances for chat with id {} by userId {}", chatId, currentUser.getId());

        return chat.getCircumstances().name();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatDTO> getAllArchivedChatsByUserId(UUID userId) {
        log.debug("Getting all archived chats by userId {}", userId);
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        validatorServiceImpl.validateChatCreationPermissions(currentUser);

        UUID currentUserId = parseUserId(currentUser.getId());
        log.info("Getting all archived chats by userId {}", userId);

        if (!currentUserId.equals(userId) && !hasAnyRoleCheckerService.hasAnyRole("ADMIN")) {
            log.error("Unauthorized access to archived chats by userId={}", userId);
            throw new UnauthorizedException("Authorities are not permitted");
        }

        log.info("Getting all archived chats by userId {}", userId);
        return chatRepository.findAllByUserIdAndIsArchivedTrue(userId)
                .stream()
                .map(ChatMapper::toDTO)
                .toList();
    }


    private UUID parseUserId(String userId) {
        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException e) {
            log.error("Invalid user ID format: {}", userId);
            throw new UnauthorizedException("Некорректный идентификатор пользователя");
        }
    }



    private Chat getOwnedOrAdminChat(UUID chatId, UserResponseDTO currentUser) {
        Chat existingChat = chatRepository.findById(chatId)
                .orElseThrow(() -> {
                    log.error("Chat with id {} not found", chatId);
                    return new ChatNotFoundExceptions("Chat has not been found");
                });

        boolean isOwner = existingChat.getUserId().toString().equals(currentUser.getId());
        boolean isAdmin = hasAnyRoleCheckerService.hasAnyRole("ADMIN");

        if (!isOwner && !isAdmin) {
            log.error("User with id {} is not allowed to access chat {}", currentUser.getId(), chatId);
            throw new UnauthorizedException("Authorities are not permitted");
        }

        return existingChat;
    }
}