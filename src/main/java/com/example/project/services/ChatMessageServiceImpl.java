package com.example.project.services;

import com.example.project.clients.AuthClient;
import com.example.project.dto.ChatMessageDTO;
import com.example.project.dto.UserResponseDTO;
import com.example.project.entity.Chat;
import com.example.project.entity.ChatMessage;
import com.example.project.enums.MessageCircumstances;
import com.example.project.enums.MessageStatus;
import com.example.project.enums.MessageType;
import com.example.project.exceptions.ChatIsArchivedException;
import com.example.project.exceptions.ChatNotFoundExceptions;
import com.example.project.exceptions.UnauthorizedException;
import com.example.project.interfaces.AiService;
import com.example.project.interfaces.ChatMsgService;
import com.example.project.mappers.ChatMessageMapper;
import com.example.project.repository.ChatMessageRepository;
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
public class ChatMessageServiceImpl implements ChatMsgService {

    private final ChatRepository chatRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AiService aiService;
    private final AuthClient authClient;

    @Override
    @Transactional
    public ChatMessageDTO sendMessage(ChatMessageDTO request) {
        log.info("Sending message to chatId={}", request.getChatId());

        validateRequest(request);

        UserResponseDTO currentUser = getAuthenticatedUser();
        UUID currentUserId = UUID.fromString(currentUser.getId());

        Chat chat = chatRepository.findById(request.getChatId())
                .orElseThrow(() -> {
                    log.error("Chat not found: {}", request.getChatId());
                    return new ChatNotFoundExceptions("Chat not found");
                });

        boolean isOwner = chat.getUserId().equals(currentUserId);
        boolean isAdmin = hasAnyRole("ADMIN");

        if (!isOwner && !isAdmin) {
            log.error("User {} does not have access to chat {}", currentUserId, chat.getId());
            throw new UnauthorizedException("You do not have access to this chat");
        }

        if (chat.isArchived()) {
            log.warn("Attempt to send message to archived chat {}", chat.getId());
            throw new ChatIsArchivedException("Chat is archived");
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. Сохраняем сообщение пользователя
        ChatMessage userMessage = ChatMessage.builder()
                .chat(chat)
                .message(request.getMessage())
                .messageStatus(MessageStatus.SENT)
                .msgcount(1L)
                .messageCircumstances(MessageCircumstances.ACTIVE)
                .messageType(MessageType.COMMAND)
                .userId(currentUserId)
                .createdAt(now)
                .build();

        chatMessageRepository.save(userMessage);
        log.info("User message saved. chatId={}, userId={}", chat.getId(), currentUserId);

        // 2. Получаем ответ ИИ
        String aiReply = aiService.generateReply(request.getMessage());

        // 3. Сохраняем ответ ассистента
        ChatMessage assistantMessage = ChatMessage.builder()
                .chat(chat)
                .message(aiReply)
                .messageStatus(MessageStatus.SENT)
                .msgcount(1L)
                .messageCircumstances(MessageCircumstances.ACTIVE)
                .messageType(MessageType.ASSISTANT)
                .userId(currentUserId)
                .createdAt(LocalDateTime.now())
                .build();

        ChatMessage savedAssistantMessage = chatMessageRepository.save(assistantMessage);

        // 4. Обновляем чат
        chat.setUpdatedAt(LocalDateTime.now());
        chatRepository.save(chat);

        log.info("Assistant reply saved successfully. chatId={}, messageId={}",
                chat.getId(), savedAssistantMessage.getId());

        return ChatMessageMapper.toDTO(savedAssistantMessage);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageDTO> getMessagesByChatId(UUID chatId) {
        return chatMessageRepository.findAllByChat_IdOrderByCreatedAtAsc(chatId)
                .stream()
                .map(ChatMessageMapper::toDTO)
                .toList();
    }

    private void validateRequest(ChatMessageDTO request) {
        if (request == null) {
            throw new IllegalArgumentException("Request cannot be null");
        }

        if (request.getChatId() == null) {
            throw new IllegalArgumentException("Chat ID is required");
        }

        if (request.getMessage() == null || request.getMessage().isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty");
        }
    }

    private UserResponseDTO getAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            throw new UnauthorizedException("JWT expired");
        }

        UserResponseDTO currentUser = authClient.getCurrentUser();

        if (currentUser == null || currentUser.getId() == null || currentUser.getId().isBlank()) {
            throw new UnauthorizedException("User not found");
        }

        return currentUser;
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
}