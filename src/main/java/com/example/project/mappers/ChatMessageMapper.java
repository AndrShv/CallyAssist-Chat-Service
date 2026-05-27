package com.example.project.mappers;

import com.example.project.dto.ChatMessageDTO;
import com.example.project.entity.Chat;
import com.example.project.entity.ChatMessage;

public class ChatMessageMapper {

    public static ChatMessageDTO toDTO(ChatMessage message) {
        return ChatMessageDTO.builder()
                .id(message.getId())
                .chatId(message.getChat() != null ? message.getChat().getId() : null)
                .message(message.getMessage())
                .messageStatus(message.getMessageStatus())
                .msgcount(message.getMsgcount())
                .messageCircumstances(message.getMessageCircumstances())
                .messageType(message.getMessageType())
                .userId(message.getUserId())
                .createdAt(message.getCreatedAt())
                .build();
    }

    public static ChatMessage toEntity(ChatMessageDTO dto) {
        Chat chat = null;

        if (dto.getChatId() != null) {
            chat = Chat.builder()
                    .id(dto.getChatId())
                    .build();
        }

        return ChatMessage.builder()
                .id(dto.getId())
                .chat(chat)
                .message(dto.getMessage())
                .messageStatus(dto.getMessageStatus())
                .msgcount(dto.getMsgcount())
                .messageCircumstances(dto.getMessageCircumstances())
                .messageType(dto.getMessageType())
                .userId(dto.getUserId())
                .createdAt(dto.getCreatedAt())
                .build();
    }
}