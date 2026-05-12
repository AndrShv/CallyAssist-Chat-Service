package com.example.project.interfaces;

import com.example.project.dto.ChatDTO;

import java.util.List;
import java.util.UUID;

public interface ChatService {

    ChatDTO createChat(ChatDTO request);

    ChatDTO updateChat(ChatDTO chatDTO);

    void deleteChat(UUID chatId);

    ChatDTO getChatById(UUID chatId);

    ChatDTO getChatByUserId(UUID userId);

    List<ChatDTO> getAllChatsByUserId(UUID userId);

    ChatDTO archiveChat(UUID chatId);

    ChatDTO unarchiveChat(UUID chatId);

    String getSubscriptionPlan(UUID chatId);

    String getChatCircumstances(UUID chatId);

    List<ChatDTO> getAllArchivedChatsByUserId(UUID userId);
}