package com.example.project.rest;

import com.example.project.dto.ChatMessageDTO;
import com.example.project.filter.JwtFilter;
import com.example.project.interfaces.ChatMsgService;
import com.example.project.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatMessageRestController.class)
@TestPropertySource(properties = {
        "AUTH_SERVICE_URL=http://localhost:8081",
        "AI_SERVICE_URL=http://localhost:8084"

})
@AutoConfigureMockMvc(addFilters = false)
public class ChatMessageRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatMsgService chatMessageService;

    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtUtil jwtUtil;

    @Autowired
    private ObjectMapper objectMapper;

    private UUID chatId;
    private ChatMessageDTO messageDTO;

    @BeforeEach
    void setUp() {
        chatId = UUID.randomUUID();
        messageDTO = new ChatMessageDTO();
        messageDTO.setChatId(chatId);
        messageDTO.setMessage("Hello, this is a test message");
    }

    @Test
    @WithMockUser
    @DisplayName("Should successfully send a message")
    void sendMessage_Success() throws Exception {
        when(chatMessageService.sendMessage(any(ChatMessageDTO.class))).thenReturn(messageDTO);

        mockMvc.perform(post("/api/chat-message/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(csrf())
                        .content(objectMapper.writeValueAsString(messageDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Hello, this is a test message"))
                .andExpect(jsonPath("$.chatId").value(chatId.toString()));
    }

    @Test
    @WithMockUser
    @DisplayName("Should return 500 when service fails")
    void sendMessage_ServerError() throws Exception {
        when(chatMessageService.sendMessage(any())).thenThrow(new RuntimeException("Service failure"));

        mockMvc.perform(post("/api/chat-message/send")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(messageDTO)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @WithMockUser
    @DisplayName("Should return list of messages for valid chatId")
    void getMessages_Success() throws Exception {
        when(chatMessageService.getMessagesByChatId(chatId)).thenReturn(List.of(messageDTO));

        mockMvc.perform(get("/api/chat-message/chat/{chatId}", chatId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].message").value("Hello, this is a test message"));
    }

    @Test
    @WithMockUser
    @DisplayName("Should return empty list when no messages found")
    void getMessages_Empty() throws Exception {
        when(chatMessageService.getMessagesByChatId(chatId)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/chat-message/chat/{chatId}", chatId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}