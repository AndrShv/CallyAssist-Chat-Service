package com.example.project.services;

import com.example.project.clients.AuthClient;
import com.example.project.dto.ChatMessageDTO;
import com.example.project.interfaces.ChatMsgService;
import com.example.project.mappers.ChatMessageMapper;
import com.example.project.repository.ChatMessageRepository;
import com.example.project.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ChatMessageServiceImpl implements ChatMsgService {

    private final ChatMsgAsyncService chatMsgAsyncService;
    private final ChatMessageRepository chatMessageRepository;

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
}