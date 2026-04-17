package com.example.project.rest;

import com.example.project.dto.ChatDTO;
import com.example.project.interfaces.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatRestController {

    private final ChatService chatService;

    @PostMapping
    public ResponseEntity<ChatDTO> createChat(@RequestBody ChatDTO chatDTO) {
        log.info("REST request to create chat");
        return ResponseEntity.ok(chatService.createChat(chatDTO));
    }

    @PutMapping
    public ResponseEntity<ChatDTO> updateChat(@RequestBody ChatDTO chatDTO) {
        log.info("REST request to update chat: {}", chatDTO.getId());
        return ResponseEntity.ok(chatService.updateChat(chatDTO));
    }

    @DeleteMapping("/{chatId}")
    public ResponseEntity<Void> deleteChat(@PathVariable UUID chatId) {
        log.info("REST request to delete chat: {}", chatId);
        chatService.deleteChat(chatId);
        return ResponseEntity.noContent().build(); 
    }

    @GetMapping("/{chatId}")
    public ResponseEntity<ChatDTO> getChatById(@PathVariable UUID chatId) {
        log.info("REST request to get chat by id: {}", chatId);
        return ResponseEntity.ok(chatService.getChatById(chatId));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ChatDTO> getChatByUserId(@PathVariable UUID userId) {
        log.info("REST request to get chat by userId: {}", userId);
        return ResponseEntity.ok(chatService.getChatByUserId(userId));
    }

    @GetMapping("/user/{userId}/all")
    public ResponseEntity<List<ChatDTO>> getAllChatsByUserId(@PathVariable String userId) {

        if (userId == null || userId.isBlank() || userId.equals("all")) {
            throw new IllegalArgumentException("Invalid userId: " + userId);
        }

        log.info("REST request to get all chats for userId: {}", userId);
        UUID userUUID = UUID.fromString(userId);

        return ResponseEntity.ok(chatService.getAllChatsByUserId(userUUID));
    }

    @GetMapping("/user/{userId}/archived")
    public ResponseEntity<List<ChatDTO>> getAllArchivedChatsByUserId(@PathVariable UUID userId) {
        log.info("REST request to get archived chats for userId: {}", userId);
        return ResponseEntity.ok(chatService.getAllArchivedChatsByUserId(userId));
    }

    @PatchMapping("/{chatId}/archive")
    public ResponseEntity<ChatDTO> archiveChat(@PathVariable UUID chatId) {
        log.info("REST request to archive chat: {}", chatId);
        return ResponseEntity.ok(chatService.archiveChat(chatId));
    }

    @PatchMapping("/{chatId}/unarchive")
    public ResponseEntity<ChatDTO> unarchiveChat(@PathVariable UUID chatId) {
        log.info("REST request to unarchive chat: {}", chatId);
        return ResponseEntity.ok(chatService.unarchiveChat(chatId));
    }

    @GetMapping("/{chatId}/subscription-plan")
    public ResponseEntity<String> getSubscriptionPlan(@PathVariable UUID chatId) {
        log.info("REST request to get subscription plan for chat: {}", chatId);
        return ResponseEntity.ok(chatService.getSubscriptionPlan(chatId));
    }

    @GetMapping("/{chatId}/circumstances")
    public ResponseEntity<String> getChatCircumstances(@PathVariable UUID chatId) {
        log.info("REST request to get circumstances for chat: {}", chatId);
        return ResponseEntity.ok(chatService.getChatCircumstances(chatId));
    }
}