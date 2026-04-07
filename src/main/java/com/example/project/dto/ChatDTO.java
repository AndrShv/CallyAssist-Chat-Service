package com.example.project.dto;


import com.example.project.enums.ChatCircumstances;
import com.example.project.enums.SubscriptionPlan;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatDTO {

    private UUID id;
    private String title;
    private UUID userId;
    private SubscriptionPlan subscriptionPlan;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private ChatCircumstances circumstances;
    private boolean isArchived;
    private List<ChatMessageDTO> messages;
}
