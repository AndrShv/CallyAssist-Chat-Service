package com.example.project.services;

import com.example.project.clients.AiServiceClient;
import com.example.project.dto.AiRequest;
import com.example.project.dto.ChatMessageDTO;
import com.example.project.dto.UserResponseDTO;
import com.example.project.entity.Chat;
import com.example.project.entity.ChatMessage;
import com.example.project.exceptions.ChatIsArchivedException;
import com.example.project.exceptions.ChatNotFoundExceptions;
import com.example.project.exceptions.UnauthorizedException;
import com.example.project.helpers.AuthenticationCheckerServiceImpl;
import com.example.project.helpers.HasAnyRoleCheckerService;
import com.example.project.helpers.ValidatorServiceImpl;
import com.example.project.repository.ChatMessageRepository;
import com.example.project.repository.ChatRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatMsgAsyncServiceTest {

    @Mock private ChatRepository chatRepository;
    @Mock private ChatMessageRepository chatMessageRepository;
    @Mock private AiServiceClient aiServiceClient;
    @Mock private AuthenticationCheckerServiceImpl authenticationCheckerService;
    @Mock private ValidatorServiceImpl validatorServiceImpl;
    @Mock private HasAnyRoleCheckerService hasAnyRoleCheckerService;
    @Mock private TransactionTemplate transactionTemplate;

    @InjectMocks
    private ChatMsgAsyncService chatMsgAsyncService;

    // --- Вспомогательный метод ---
    private UserResponseDTO createMockUser(UUID id) {
        UserResponseDTO user = new UserResponseDTO();
        user.setId(id.toString());
        return user;
    }

    // ==========================================
    // 1. Тесты для sendMessage
    // ==========================================

    @Test
    @DisplayName("sendMessage: Success as owner")
    void sendMessage_SuccessOwner() {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Chat chat = Chat.builder().id(chatId).userId(userId).isArchived(false).build();
        ChatMessageDTO request = new ChatMessageDTO();
        request.setChatId(chatId);
        request.setMessage("Test");

        when(authenticationCheckerService.getAuthenticatedUser()).thenReturn(createMockUser(userId));
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        assertDoesNotThrow(() -> chatMsgAsyncService.sendMessage(request));
        verify(chatMessageRepository).save(any());
    }

    @Test
    @DisplayName("sendMessage: Success as ADMIN")
    void sendMessage_AdminSuccess() {
        UUID chatId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Chat chat = Chat.builder().id(chatId).userId(UUID.randomUUID()).isArchived(false).build();
        ChatMessageDTO request = new ChatMessageDTO();
        request.setChatId(chatId);

        when(authenticationCheckerService.getAuthenticatedUser()).thenReturn(createMockUser(adminId));
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
        when(hasAnyRoleCheckerService.hasAnyRole("ADMIN")).thenReturn(true);

        assertDoesNotThrow(() -> chatMsgAsyncService.sendMessage(request));
    }

    @Test
    @DisplayName("sendMessage: Unauthorized")
    void sendMessage_Unauthorized() {
        UUID chatId = UUID.randomUUID();
        Chat chat = Chat.builder().id(chatId).userId(UUID.randomUUID()).build();

        when(authenticationCheckerService.getAuthenticatedUser()).thenReturn(createMockUser(UUID.randomUUID()));
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
        when(hasAnyRoleCheckerService.hasAnyRole("ADMIN")).thenReturn(false);

        ChatMessageDTO request = new ChatMessageDTO();
        request.setChatId(chatId);

        assertThrows(UnauthorizedException.class, () -> chatMsgAsyncService.sendMessage(request));
    }

    @Test
    @DisplayName("sendMessage: Chat Archived")
    void sendMessage_Archived() {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Chat chat = Chat.builder().id(chatId).userId(userId).isArchived(true).build();

        when(authenticationCheckerService.getAuthenticatedUser()).thenReturn(createMockUser(userId));
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        ChatMessageDTO request = new ChatMessageDTO();
        request.setChatId(chatId);

        assertThrows(ChatIsArchivedException.class, () -> chatMsgAsyncService.sendMessage(request));
    }

    @Test
    @DisplayName("sendMessage: Not Found")
    void sendMessage_NotFound() {
        UUID chatId = UUID.randomUUID();
        when(authenticationCheckerService.getAuthenticatedUser()).thenReturn(createMockUser(UUID.randomUUID()));
        when(chatRepository.findById(chatId)).thenReturn(Optional.empty());

        ChatMessageDTO request = new ChatMessageDTO();
        request.setChatId(chatId);

        assertThrows(ChatNotFoundExceptions.class, () -> chatMsgAsyncService.sendMessage(request));
    }

    // ==========================================
    // 2. Тесты для saveAssistantMessage
    // ==========================================

    @Test
    @DisplayName("saveAssistantMessage: Success")
    void saveAssistantMessage_Success() {
        UUID chatId = UUID.randomUUID();
        Chat chat = Chat.builder().id(chatId).build();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        chatMsgAsyncService.saveAssistantMessage(chatId, "AI", UUID.randomUUID());

        verify(chatMessageRepository).save(any());
        verify(chatRepository).save(chat);
    }

    @Test
    @DisplayName("saveAssistantMessage: Chat Not Found")
    void saveAssistantMessage_NotFound() {
        UUID chatId = UUID.randomUUID();
        when(chatRepository.findById(chatId)).thenReturn(Optional.empty());

        assertThrows(ChatNotFoundExceptions.class, () ->
                chatMsgAsyncService.saveAssistantMessage(chatId, "AI", UUID.randomUUID())
        );
    }

    // ==========================================
    // 3. Тесты для sendAiResponseAsync
    // ==========================================

    @Test
    @DisplayName("sendAiResponseAsync: Success")
    void sendAiResponseAsync_Success() {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(aiServiceClient.generateReply(any(AiRequest.class))).thenReturn("AI Reply");

        when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(null);
        });

        when(chatRepository.findById(chatId)).thenReturn(Optional.of(new Chat()));

        chatMsgAsyncService.sendAiResponseAsync(chatId, "User text", userId);

        verify(aiServiceClient).generateReply(any());
        verify(chatMessageRepository).save(any());
    }

    @Test
    @DisplayName("sendAiResponseAsync: Service Failure")
    void sendAiResponseAsync_Fail() {
        when(aiServiceClient.generateReply(any())).thenThrow(new RuntimeException("AI Error"));

        assertDoesNotThrow(() -> chatMsgAsyncService.sendAiResponseAsync(UUID.randomUUID(), "text", UUID.randomUUID()));
        verifyNoInteractions(transactionTemplate);
    }
}