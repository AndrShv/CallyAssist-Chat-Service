package com.example.project.dto;

import com.example.project.enums.MessageCircumstances;
import com.example.project.enums.MessageStatus;
import com.example.project.enums.MessageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageDTO {

    private UUID id;
    private UUID chatId;
    private String message;
    private MessageStatus messageStatus;
    private Long msgcount;
    private MessageCircumstances messageCircumstances;
    private MessageType messageType;
    private UUID userId;
    private LocalDateTime createdAt;
}