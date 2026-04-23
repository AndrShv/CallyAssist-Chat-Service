package com.example.project.rest;

import com.example.project.dto.ChatMessageDTO;
import com.example.project.interfaces.ChatMsgService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/chat-message")
@RequiredArgsConstructor
public class ChatMessageRestController {

    private final ChatMsgService chatMessageService;

    @PostMapping("/send")
    public ResponseEntity<ChatMessageDTO> sendMessage(@RequestBody ChatMessageDTO request) {
        log.info("REST request to send message to chat {}", request.getChatId());
        return ResponseEntity.ok(chatMessageService.sendMessage(request));
    }

    @GetMapping("/chat/{chatId}")
    public ResponseEntity<List<ChatMessageDTO>> getMessages(@PathVariable UUID chatId) {
        log.info("REST request to get messages by chatId {}", chatId);
        return ResponseEntity.ok(chatMessageService.getMessagesByChatId(chatId));
    }
}