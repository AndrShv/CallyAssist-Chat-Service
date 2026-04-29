package com.example.project.interfaces;

import com.example.project.dto.ChatMessageDTO;

import java.util.List;
import java.util.UUID;

public interface ChatMsgService {
    ChatMessageDTO sendMessage(ChatMessageDTO request);

    List<ChatMessageDTO> getMessagesByChatId(UUID chatId);
}
