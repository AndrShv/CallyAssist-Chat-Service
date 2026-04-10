package com.example.project.mappers;

import com.example.project.dto.ChatDTO;
import com.example.project.entity.Chat;

import java.util.stream.Collectors;

public class ChatMapper {

    public static ChatDTO toDTO(Chat chat) {
        return ChatDTO.builder()
                .id(chat.getId())
                .title(chat.getTitle())
                .userId(chat.getUserId())
                .subscriptionPlan(chat.getSubscriptionPlan())
                .createdAt(chat.getCreatedAt())
                .updatedAt(chat.getUpdatedAt())
                .circumstances(chat.getCircumstances())
                .isArchived(chat.isArchived())
                .messages(
                        chat.getMessages() == null ? null :
                                chat.getMessages()
                                .stream()
                                .map(com.example.project.mappers.ChatMessageMapper::toDTO)
                                .collect(Collectors.toList())
                )
                .build();
    }

    public static Chat toEntity(ChatDTO dto) {
        return Chat.builder()
                .id(dto.getId())
                .title(dto.getTitle())
                .userId(dto.getUserId())
                .subscriptionPlan(dto.getSubscriptionPlan())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .circumstances(dto.getCircumstances())
                .isArchived(dto.isArchived())
                .messages(
                        dto.getMessages() == null ? null :
                                dto.getMessages()
                                .stream()
                                .map(com.example.project.mappers.ChatMessageMapper::toEntity)
                                .collect(Collectors.toList())
                )
                .build();
    }
}