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
import java.util.concurrent.ExecutorService;

@Service
@Slf4j
@RequiredArgsConstructor
public class ChatMessageServiceImpl implements ChatMsgService {

    private final ChatRepository chatRepository;
    private final ChatMsgAsyncService chatMsgAsyncService;
    private final ChatMessageRepository chatMessageRepository;
    private final AiService aiService;
    private final AuthClient authClient;

    @Override
    public ChatMessageDTO sendMessage(ChatMessageDTO request) {
        log.info("Delegating sendMessage to ChatMsgAsyncService for chatId={}", request.getChatId());
        return chatMsgAsyncService.sendMessage(request);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageDTO> getMessagesByChatId(UUID chatId) {
        return chatMessageRepository.findAllByChat_IdOrderByCreatedAtAsc(chatId)
                .stream()
                .map(ChatMessageMapper::toDTO)
                .toList();
    }
//c7782598-abed-457b-9558-aeb01c32decb
}