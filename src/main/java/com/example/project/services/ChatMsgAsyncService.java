package com.example.project.services;

import com.example.project.clients.AiServiceClient;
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
import com.example.project.mappers.ChatMessageMapper;
import com.example.project.repository.ChatMessageRepository;
import com.example.project.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMsgAsyncService {
    private final ExecutorService virtualThreadExecutor;
    private final AuthClient authClient;
    private final ChatRepository chatRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AiServiceClient aiServiceClient;

    @Transactional
    public ChatMessageDTO sendMessage(ChatMessageDTO request) {
        log.info("Processing sendMessage for chatId={}", request.getChatId());

        validateRequest(request);
        UserResponseDTO currentUser = getAuthenticatedUser();
        UUID currentUserId = UUID.fromString(currentUser.getId());

        Chat chat = chatRepository.findById(request.getChatId())
                .orElseThrow(() -> new ChatNotFoundExceptions("Chat not found"));

        if (!chat.getUserId().equals(currentUserId) && !hasAnyRole("ADMIN")) {
            throw new UnauthorizedException("No access to this chat");
        }

        if (chat.isArchived()) {
            throw new ChatIsArchivedException("Chat is archived");
        }

        ChatMessage userMessage = ChatMessage.builder()
                .chat(chat)
                .message(request.getMessage())
                .messageStatus(MessageStatus.SENT)
                .msgcount(1L)
                .messageCircumstances(MessageCircumstances.ACTIVE)
                .messageType(MessageType.COMMAND)
                .userId(currentUserId)
                .createdAt(LocalDateTime.now())
                .build();

        chatMessageRepository.save(userMessage);

        sendAiResponseAsync(chat.getId(), request.getMessage(), currentUserId);

        return ChatMessageMapper.toDTO(userMessage);
    }

    private void sendAiResponseAsync(UUID chatId, String userText, UUID userId) {
        String token = (String) SecurityContextHolder.getContext().getAuthentication().getCredentials();

        CompletableFuture.runAsync(() -> {
            log.info("Starting Async AI generation for chat {}", chatId);
            try {
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userId.toString(), token, null);
                SecurityContextHolder.getContext().setAuthentication(auth);


                String aiReply = aiServiceClient.generateReply(userText, userId);

                saveAssistantMessage(chatId, aiReply, userId);

                log.info("Async AI response successfully saved for chat {}", chatId);
            } catch (Exception e) {
                log.error("Failed to process async AI response for chat {}: {}", chatId, e.getMessage());
            } finally {
                SecurityContextHolder.clearContext();
            }
        }, virtualThreadExecutor);
    }

    @Transactional
    protected void saveAssistantMessage(UUID chatId, String reply, UUID userId) {
        Chat chat = chatRepository.findById(chatId)
                .orElseThrow(() -> new ChatNotFoundExceptions("Chat not found in async thread"));

        ChatMessage assistantMessage = ChatMessage.builder()
                .chat(chat)
                .message(reply)
                .messageStatus(MessageStatus.SENT)
                .msgcount(1L)
                .messageCircumstances(MessageCircumstances.ACTIVE)
                .messageType(MessageType.ASSISTANT)
                .userId(userId)
                .createdAt(LocalDateTime.now())
                .build();

        chatMessageRepository.save(assistantMessage);

        chat.setUpdatedAt(LocalDateTime.now());
        chatRepository.save(chat);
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
