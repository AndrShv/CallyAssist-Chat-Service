package com.example.project.services;

import com.example.project.clients.AiServiceClient;
import com.example.project.clients.AuthClient;
import com.example.project.dto.AiRequest;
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
import com.example.project.helpers.AuthenticationCheckerServiceImpl;
import com.example.project.helpers.HasAnyRoleCheckerService;
import com.example.project.mappers.ChatMessageMapper;
import com.example.project.repository.ChatMessageRepository;
import com.example.project.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.LocalDateTime;
import java.util.UUID;


@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMsgAsyncService {

    private final AuthClient authClient;
    private final ChatRepository chatRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AiServiceClient aiServiceClient;
    private final TransactionTemplate transactionTemplate;
    private final HasAnyRoleCheckerService hasAnyRoleCheckerService;
    private final AuthenticationCheckerServiceImpl authenticationCheckerService;
    @Transactional
    public ChatMessageDTO sendMessage(ChatMessageDTO request) {
        log.info("Processing sendMessage for chatId={}", request.getChatId());

        validateRequest(request);
        UserResponseDTO currentUser = authenticationCheckerService.getAuthenticatedUser();
        UUID currentUserId = UUID.fromString(currentUser.getId());

        Chat chat = chatRepository.findById(request.getChatId())
                .orElseThrow(() -> new ChatNotFoundExceptions("Chat not found"));

        if (!chat.getUserId().equals(currentUserId) && !hasAnyRoleCheckerService.hasAnyRole("ADMIN")) {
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


    @Async("chatExecutor")
    public void sendAiResponseAsync(UUID chatId, String userText, UUID userId) {
        try {
            AiRequest aiRequest = new AiRequest(userText, userId);

            String aiReply = aiServiceClient.generateReply(aiRequest);

            transactionTemplate.execute(status -> {
                saveAssistantMessage(chatId, aiReply, userId);
                return null;
            });

            log.info("AI response saved for chat {}", chatId);
        } catch (Exception e) {
            log.error("AI Async Error: {}", e.getMessage(), e);
        }
    }
    @Transactional
    public void saveAssistantMessage(UUID chatId, String reply, UUID userId) {
        Chat chat = chatRepository.findById(chatId)
                .orElseThrow(() -> new ChatNotFoundExceptions("Chat not found"));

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


}