package com.example.project.services;


import com.example.project.dto.ChatMessageDTO;
import com.example.project.entity.ChatMessage;
import com.example.project.repository.ChatMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatMessageServiceImplTest {

    @Mock
    private ChatMsgAsyncService chatMsgAsyncService;

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @InjectMocks
    private ChatMessageServiceImpl chatMessageService;

    private ChatMessageDTO messageDTO;
    private UUID chatId;

    @BeforeEach
    void setUp() {
        chatId = UUID.randomUUID();
        messageDTO = new ChatMessageDTO();
        messageDTO.setChatId(chatId);
        messageDTO.setMessage("Hello, this is a test message");
    }

    @Test
    void sendMessage_shouldDelegateToAsyncService() {
        when(chatMsgAsyncService.sendMessage(any(ChatMessageDTO.class))).thenReturn(messageDTO);

        ChatMessageDTO result = chatMessageService.sendMessage(messageDTO);

        assertNotNull(result);
        assertEquals(messageDTO.getMessage(), result.getMessage());
        verify(chatMsgAsyncService, times(1)).sendMessage(messageDTO);
    }

    @Test
    void getMessagesByChatId_shouldReturnListOfDTOs() {
        ChatMessage entity = new ChatMessage();
        entity.setMessage("Database message");

        when(chatMessageRepository.findAllByChat_IdOrderByCreatedAtAsc(chatId))
                .thenReturn(List.of(entity));

        List<ChatMessageDTO> result = chatMessageService.getMessagesByChatId(chatId);

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
        assertEquals("Database message", result.get(0).getMessage());
        verify(chatMessageRepository).findAllByChat_IdOrderByCreatedAtAsc(chatId);
    }

    @Test
    void getMessagesByChatId_shouldReturnEmptyList_whenNoMessagesExist() {
        when(chatMessageRepository.findAllByChat_IdOrderByCreatedAtAsc(chatId))
                .thenReturn(List.of());

        List<ChatMessageDTO> result = chatMessageService.getMessagesByChatId(chatId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(chatMessageRepository).findAllByChat_IdOrderByCreatedAtAsc(chatId);
    }

    @Test
    void sendMessage_shouldPropagateException_whenAsyncServiceThrows() {
        when(chatMsgAsyncService.sendMessage(any()))
                .thenThrow(new RuntimeException("Async failure"));

        assertThrows(RuntimeException.class, () -> chatMessageService.sendMessage(messageDTO));
        verify(chatMsgAsyncService).sendMessage(messageDTO);
    }

    @Test
    void getMessagesByChatId_shouldVerifyOrderOfRepositoryCall() {
        when(chatMessageRepository.findAllByChat_IdOrderByCreatedAtAsc(chatId))
                .thenReturn(List.of());

        chatMessageService.getMessagesByChatId(chatId);

        verify(chatMessageRepository).findAllByChat_IdOrderByCreatedAtAsc(chatId);
    }
}
