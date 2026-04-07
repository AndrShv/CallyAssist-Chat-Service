package com.example.project.mapper;

import com.example.project.dto.ChatMessageDTO;
import com.example.project.entity.ChatMessage;

public class ChatMessageMapper {

    public static ChatMessageDTO toDTO(ChatMessage message) {
        return ChatMessageDTO.builder()
                .id(message.getId())
                .chatId(message.getChatId())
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
        return ChatMessage.builder()
                .id(dto.getId())
                .chatId(dto.getChatId())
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