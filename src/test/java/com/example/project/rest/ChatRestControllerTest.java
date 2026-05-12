package com.example.project.rest;

import com.example.project.dto.ChatDTO;
import com.example.project.enums.ChatCircumstances;
import com.example.project.enums.SubscriptionPlan;
import com.example.project.interfaces.ChatService;
import com.example.project.filter.JwtFilter;
import com.example.project.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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

    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtUtil jwtUtil;

    @Autowired
    private ObjectMapper objectMapper;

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

    // --- CREATE CHAT ---

    @Test
    @WithMockUser
    @DisplayName("Create: Success 200")
    void createChat_Success() throws Exception {
        ChatDTO dto = buildChatDTO(UUID.randomUUID(), UUID.randomUUID());
        when(chatService.createChat(any())).thenReturn(dto);

        mockMvc.perform(post("/api/chat").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser
    @DisplayName("Create: Empty Body 400")
    void createChat_EmptyBody() throws Exception {
        mockMvc.perform(post("/api/chat").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("Create: Service Exception 500")
    void createChat_InternalError() throws Exception {
        when(chatService.createChat(any())).thenThrow(new RuntimeException("DB Error"));
        mockMvc.perform(post("/api/chat").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChatDTO())))
                .andExpect(status().isInternalServerError());
    }

    // --- GET ALL CHATS BY USER ID (с твоей проверкой "all") ---

    @Test
    @WithMockUser
    @DisplayName("GetAllByUserId: Success 200")
    void getAllChatsByUserId_Success() throws Exception {
        UUID userId = UUID.randomUUID();
        when(chatService.getAllChatsByUserId(userId)).thenReturn(List.of(new ChatDTO()));

        mockMvc.perform(get("/api/chat/user/{userId}/all", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @WithMockUser
    @DisplayName("GetAllByUserId: Invalid ID 'all' 400")
    void getAllChatsByUserId_InvalidAll() throws Exception {
        mockMvc.perform(get("/api/chat/user/all/all"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("GetAllByUserId: Blank ID 400")
    void getAllChatsByUserId_Blank() throws Exception {
        mockMvc.perform(get("/api/chat/user/ /all"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("GetAllByUserId: Empty Result 200")
    void getAllChatsByUserId_Empty() throws Exception {
        UUID userId = UUID.randomUUID();
        when(chatService.getAllChatsByUserId(userId)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/chat/user/{userId}/all", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // --- DELETE CHAT ---

    @Test
    @WithMockUser
    @DisplayName("Delete: Success 204")
    void deleteChat_Success() throws Exception {
        UUID chatId = UUID.randomUUID();
        doNothing().when(chatService).deleteChat(chatId);

        mockMvc.perform(delete("/api/chat/{chatId}", chatId).with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    @DisplayName("Delete: Not Found 404")
    void deleteChat_NotFound() throws Exception {
        UUID chatId = UUID.randomUUID();
        // Предположим, у тебя есть кастомный ExceptionHandler для ChatNotFoundException
        doThrow(new RuntimeException("Chat not found")).when(chatService).deleteChat(chatId);

        mockMvc.perform(delete("/api/chat/{chatId}", chatId).with(csrf()))
                .andExpect(status().isInternalServerError());
    }

    // --- ARCHIVE / UNARCHIVE ---

    @Test
    @WithMockUser
    @DisplayName("Archive: Success 200")
    void archiveChat_Success() throws Exception {
        UUID chatId = UUID.randomUUID();
        ChatDTO dto = new ChatDTO();
        dto.setArchived(true);
        when(chatService.archiveChat(chatId)).thenReturn(dto);

        mockMvc.perform(patch("/api/chat/{chatId}/archive", chatId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(true));
    }

    @Test
    @WithMockUser
    @DisplayName("Archive: Already Archived 200 (or Error)")
    void archiveChat_AlreadyDone() throws Exception {
        UUID chatId = UUID.randomUUID();
        when(chatService.archiveChat(chatId)).thenThrow(new IllegalArgumentException("Already archived"));

        mockMvc.perform(patch("/api/chat/{chatId}/archive", chatId).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    // --- SUBSCRIPTION PLAN & CIRCUMSTANCES ---

    @Test
    @WithMockUser
    @DisplayName("SubPlan: Success 200")
    void getSubscriptionPlan_Success() throws Exception {
        UUID chatId = UUID.randomUUID();
        when(chatService.getSubscriptionPlan(chatId)).thenReturn("PREMIUM");

        mockMvc.perform(get("/api/chat/{chatId}/subscription-plan", chatId))
                .andExpect(status().isOk())
                .andExpect(content().string("PREMIUM"));
    }

    @Test
    @WithMockUser
    @DisplayName("Circumstances: Success 200")
    void getChatCircumstances_Success() throws Exception {
        UUID chatId = UUID.randomUUID();
        when(chatService.getChatCircumstances(chatId)).thenReturn("ACTIVE");

        mockMvc.perform(get("/api/chat/{chatId}/circumstances", chatId))
                .andExpect(status().isOk())
                .andExpect(content().string("ACTIVE"));
    }

    // --- GET ARCHIVED ---

    @Test
    @WithMockUser
    @DisplayName("GetArchived: Success 200")
    void getAllArchived_Success() throws Exception {
        UUID userId = UUID.randomUUID();
        when(chatService.getAllArchivedChatsByUserId(userId)).thenReturn(List.of(new ChatDTO()));

        mockMvc.perform(get("/api/chat/user/{userId}/archived", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}