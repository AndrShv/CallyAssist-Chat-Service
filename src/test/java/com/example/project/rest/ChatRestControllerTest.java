package com.example.project.rest;

import com.example.project.dto.ChatDTO;
import com.example.project.enums.ChatCircumstances;
import com.example.project.enums.SubscriptionPlan;
import com.example.project.interfaces.ChatService;
import com.example.project.filter.JwtFilter;
import com.example.project.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatRestController.class)
@TestPropertySource(properties = {
        "AUTH_SERVICE_URL=http://localhost:8081",
        "AI_SERVICE_URL=http://localhost:8084"

})
@AutoConfigureMockMvc(addFilters = false)

class ChatRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatService chatService;

    @Autowired
    private ObjectMapper objectMapper;


    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtUtil jwtUtil;


    private ChatDTO buildChatDTO(UUID chatId, UUID userId) {
        return ChatDTO.builder()
                .id(chatId)
                .title("Test chat")
                .userId(userId)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .circumstances(ChatCircumstances.ACTIVE)
                .isArchived(false)
                .build();
    }

    @Test
    @WithMockUser(roles = "USER")
    void createChat_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);

        when(chatService.createChat(any(ChatDTO.class))).thenReturn(dto);

        mockMvc.perform(post("/api/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Test chat"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateChat_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);

        when(chatService.updateChat(any(ChatDTO.class))).thenReturn(dto);

        mockMvc.perform(put("/api/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(chatId.toString()));
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteChat_shouldReturn204() throws Exception {
        UUID chatId = UUID.randomUUID();

        doNothing().when(chatService).deleteChat(chatId);

        mockMvc.perform(delete("/api/chat/{chatId}", chatId).with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "USER")
    void getChatById_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);

        when(chatService.getChatById(chatId)).thenReturn(dto);

        mockMvc.perform(get("/api/chat/{chatId}", chatId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(chatId.toString()));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getChatByUserId_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);

        when(chatService.getChatByUserId(userId)).thenReturn(dto);

        mockMvc.perform(get("/api/chat/user/{userId}", userId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllChatsByUserId_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);

        when(chatService.getAllChatsByUserId(userId)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/chat/user/{userId}/all", userId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test chat"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void archiveChat_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);
        dto.setArchived(true);

        when(chatService.archiveChat(chatId)).thenReturn(dto);

        mockMvc.perform(patch("/api/chat/{chatId}/archive", chatId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(true));
    }

    @Test
    @WithMockUser(roles = "USER")
    void unarchiveChat_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);
        dto.setArchived(false);

        when(chatService.unarchiveChat(chatId)).thenReturn(dto);

        mockMvc.perform(patch("/api/chat/{chatId}/unarchive", chatId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(false));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getSubscriptionPlan_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();

        when(chatService.getSubscriptionPlan(chatId)).thenReturn("FREE");

        mockMvc.perform(get("/api/chat/{chatId}/subscription-plan", chatId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("FREE"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getChatCircumstances_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();

        when(chatService.getChatCircumstances(chatId)).thenReturn("TEXT_CHAT");

        mockMvc.perform(get("/api/chat/{chatId}/circumstances", chatId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("TEXT_CHAT"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllArchivedChatsByUserId_shouldReturn200() throws Exception {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChatDTO dto = buildChatDTO(chatId, userId);
        dto.setArchived(true);

        when(chatService.getAllArchivedChatsByUserId(userId)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/chat/user/{userId}/archived", userId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].archived").value(true));
    }
}
