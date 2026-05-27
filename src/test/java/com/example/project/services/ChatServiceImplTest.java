package com.example.project.services;


import com.example.project.clients.AuthClient;
import com.example.project.dto.ChatDTO;
import com.example.project.dto.SubscriptionInfoDTO;
import com.example.project.dto.UserResponseDTO;
import com.example.project.entity.Chat;
import com.example.project.enums.ChatCircumstances;
import com.example.project.enums.Role;
import com.example.project.enums.SubscriptionPlan;
import com.example.project.exceptions.*;
import com.example.project.helpers.AuthenticationCheckerServiceImpl;
import com.example.project.helpers.HasAnyRoleCheckerService;
import com.example.project.helpers.ValidatorServiceImpl;
import com.example.project.repository.ChatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class ChatServiceImplTest {

    @Mock
    private AuthClient authClient;

    @Mock
    private ChatRepository chatRepository;

    @InjectMocks
    private ChatServiceImpl chatService;



    @Mock
    private HasAnyRoleCheckerService hasAnyRoleCheckerService;

    @Mock
    private ValidatorServiceImpl validatorServiceImpl;

    @Mock
    private AuthenticationCheckerServiceImpl authenticationCheckerService;

    private UUID userId;
    private UUID chatId;
    private UserResponseDTO currentUser;
    private SubscriptionInfoDTO subscriptionInfo;

    private Chat chat;
    private ChatDTO chatDTO;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        chatId = UUID.randomUUID();

        currentUser = UserResponseDTO.builder()
                .id(userId.toString())
                .username("andrew")
                .role(String.valueOf(Role.USER))
                .token("valid-jwt")
                .build();

        subscriptionInfo = SubscriptionInfoDTO.builder()
                .subscriptionPlan(SubscriptionPlan.FREE)
                .active(true)
                .subscriptionExpiresAt(LocalDateTime.now().plusDays(30))
                .build();

        chat = Chat.builder()
                .id(chatId)
                .title("Test chat")
                .userId(userId)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .circumstances(ChatCircumstances.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .isArchived(false)
                .build();

        chatDTO = ChatDTO.builder()
                .id(chatId)
                .title("Test chat")
                .userId(userId)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .circumstances(ChatCircumstances.ACTIVE)
                .isArchived(false)
                .build();
    }

    private void mockAuthAsUser() {
        lenient().when(authClient.getCurrentUser()).thenReturn(currentUser);
        when(authenticationCheckerService.getAuthenticatedUser()).thenReturn(currentUser);
    }

    private void mockAuthAsAdmin() {
        currentUser.setRole("ADMIN");

        when(authenticationCheckerService.getAuthenticatedUser()).thenReturn(currentUser);

        when(hasAnyRoleCheckerService.hasAnyRole("ADMIN")).thenReturn(true);
    }

    // =========================================================
    // createChat
    // =========================================================

    @Test
    void createChat_shouldCreateSuccessfully() {
        mockAuthAsUser();
        when(authClient.getSubscriptionInfo(userId)).thenReturn(subscriptionInfo);
        when(chatRepository.save(any(Chat.class))).thenReturn(chat);

        ChatDTO result = chatService.createChat(chatDTO);

        assertNotNull(result);
        assertEquals("Test chat", result.getTitle());
        verify(chatRepository).save(any(Chat.class));
    }
    @Test
    void createChat_shouldThrowWhenTitleIsBlank() {

        chatDTO.setTitle(" ");
        doThrow(new IllegalArgumentException("Title cannot be blank"))
                .when(validatorServiceImpl).validateChatRequest(chatDTO);

        assertThrows(IllegalArgumentException.class, () -> chatService.createChat(chatDTO));

        verify(authenticationCheckerService, never()).getAuthenticatedUser();
        verify(chatRepository, never()).save(any());
    }

    @Test
    void createChat_shouldThrowWhenUserInactive() {
        mockAuthAsUser();
        subscriptionInfo.setActive(false);
        when(authClient.getSubscriptionInfo(userId)).thenReturn(subscriptionInfo);

        doThrow(new UserIsNotActiveException("User is not active"))
                .when(validatorServiceImpl).validateUserSubscription(subscriptionInfo);

        assertThrows(UserIsNotActiveException.class, () -> chatService.createChat(chatDTO));

        verify(chatRepository, never()).save(any());
    }
    @Test
    void createChat_shouldThrowWhenUnauthorized() {
        when(authenticationCheckerService.getAuthenticatedUser())
                .thenThrow(new UnauthorizedException("User is not authorized"));

        assertThrows(UnauthorizedException.class, () ->
                chatService.createChat(chatDTO)
        );

        verify(chatRepository, never()).save(any());
    }
    @Test
    void createChat_shouldThrowWhenUserHasNoRole() {
        when(authenticationCheckerService.getAuthenticatedUser())
                .thenThrow(new RoleIsNotExistingException("Role not found"));

        assertThrows(RoleIsNotExistingException.class, () ->
                chatService.createChat(chatDTO)
        );
        verify(chatRepository, never()).save(any());
    }

    // =========================================================
    // updateChat
    // =========================================================

    @Test
    void updateChat_shouldUpdateSuccessfully() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
        when(authClient.getSubscriptionInfo(userId)).thenReturn(subscriptionInfo);
        when(chatRepository.save(any(Chat.class))).thenReturn(chat);

        ChatDTO result = chatService.updateChat(chatDTO);

        assertNotNull(result);
        verify(chatRepository).save(any(Chat.class));
    }

    @Test
    void updateChat_shouldThrowWhenChatNotFound() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.empty());

        assertThrows(ChatNotFoundExceptions.class, () -> chatService.updateChat(chatDTO));
    }

    @Test
    void updateChat_shouldThrowWhenNotOwner() {
        mockAuthAsUser();
        chat.setUserId(UUID.randomUUID());
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        assertThrows(UnauthorizedException.class, () -> chatService.updateChat(chatDTO));
    }

    @Test
    void updateChat_shouldThrowWhenInactiveUser() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        subscriptionInfo.setActive(false);
        when(authClient.getSubscriptionInfo(userId)).thenReturn(subscriptionInfo);

        doThrow(new UserIsNotActiveException("User is not active"))
                .when(validatorServiceImpl).validateUserSubscription(subscriptionInfo);
        assertThrows(UserIsNotActiveException.class, () -> chatService.updateChat(chatDTO));

        verify(chatRepository, never()).save(any());
    }
    @Test
    void updateChat_shouldAllowAdmin() {
        mockAuthAsAdmin();
        chat.setUserId(UUID.randomUUID());
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
        when(authClient.getSubscriptionInfo(userId)).thenReturn(subscriptionInfo);
        when(chatRepository.save(any(Chat.class))).thenReturn(chat);

        ChatDTO result = chatService.updateChat(chatDTO);

        assertNotNull(result);
        verify(chatRepository).save(any(Chat.class));
    }

    // =========================================================
    // deleteChat
    // =========================================================

    @Test
    void deleteChat_shouldDeleteSuccessfully() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        chatService.deleteChat(chatId);

        verify(chatRepository).delete(chat);
    }

    @Test
    void deleteChat_shouldThrowWhenNotFound() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.empty());

        assertThrows(ChatNotFoundExceptions.class, () -> chatService.deleteChat(chatId));
    }

    @Test
    void deleteChat_shouldThrowWhenNotOwner() {
        mockAuthAsUser();
        chat.setUserId(UUID.randomUUID());
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        assertThrows(UnauthorizedException.class, () -> chatService.deleteChat(chatId));
    }

    @Test
    void deleteChat_shouldAllowAdmin() {
        mockAuthAsAdmin();
        chat.setUserId(UUID.randomUUID());
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        chatService.deleteChat(chatId);

        verify(chatRepository).delete(chat);
    }

    // =========================================================
    // getChatById
    // =========================================================

    @Test
    void getChatById_shouldReturnChat() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        ChatDTO result = chatService.getChatById(chatId);

        assertNotNull(result);
        assertEquals(chatId, result.getId());
    }

    @Test
    void getChatById_shouldThrowWhenArchived() {
        mockAuthAsUser();
        chat.setArchived(true);
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        assertThrows(ChatIsArchivedException.class, () -> chatService.getChatById(chatId));
    }

    @Test
    void getChatById_shouldThrowWhenNotFound() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.empty());

        assertThrows(ChatNotFoundExceptions.class, () -> chatService.getChatById(chatId));
    }

    // =========================================================
    // getChatByUserId
    // =========================================================

    @Test
    void getChatByUserId_shouldReturnChat() {
        mockAuthAsUser();
        when(chatRepository.findByUserId(userId)).thenReturn(Optional.of(chat));

        ChatDTO result = chatService.getChatByUserId(userId);

        assertNotNull(result);
        assertEquals(userId, result.getUserId());
    }

    @Test
    void getChatByUserId_shouldThrowWhenNotFound() {
        mockAuthAsUser();
        when(chatRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(ChatNotFoundByUserIdException.class, () -> chatService.getChatByUserId(userId));
    }

    @Test
    void getChatByUserId_shouldThrowWhenArchived() {
        mockAuthAsUser();
        chat.setArchived(true);
        when(chatRepository.findByUserId(userId)).thenReturn(Optional.of(chat));

        assertThrows(ChatIsArchivedException.class, () -> chatService.getChatByUserId(userId));
    }

    // =========================================================
    // getAllChatsByUserId
    // =========================================================

    @Test
    void getAllChatsByUserId_shouldReturnChats() {
        mockAuthAsUser();
        when(chatRepository.findAllByUserId(userId)).thenReturn(List.of(chat));

        List<ChatDTO> result = chatService.getAllChatsByUserId(userId);

        assertEquals(1, result.size());
    }

    @Test
    void getAllChatsByUserId_shouldFilterArchivedChats() {
        mockAuthAsUser();
        Chat archivedChat = Chat.builder()
                .id(UUID.randomUUID())
                .title("Archived")
                .userId(userId)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .circumstances(ChatCircumstances.ACTIVE)
                .isArchived(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(chatRepository.findAllByUserId(userId)).thenReturn(List.of(chat, archivedChat));

        List<ChatDTO> result = chatService.getAllChatsByUserId(userId);

        assertEquals(1, result.size());
    }

    // =========================================================
    // archive / unarchive
    // =========================================================

    @Test
    void archiveChat_shouldArchiveSuccessfully() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
        when(chatRepository.save(any(Chat.class))).thenReturn(chat);

        ChatDTO result = chatService.archiveChat(chatId);

        assertNotNull(result);
        verify(chatRepository).save(any(Chat.class));
    }

    @Test
    void archiveChat_shouldThrowWhenAlreadyArchived() {
        mockAuthAsUser();
        chat.setArchived(true);
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        assertThrows(ChatIsArchivedException.class, () -> chatService.archiveChat(chatId));
    }

    @Test
    void unarchiveChat_shouldUnarchiveSuccessfully() {
        mockAuthAsUser();
        chat.setArchived(true);
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
        when(chatRepository.save(any(Chat.class))).thenReturn(chat);

        ChatDTO result = chatService.unarchiveChat(chatId);

        assertNotNull(result);
        verify(chatRepository).save(any(Chat.class));
    }

    // =========================================================
    // subscription / circumstances
    // =========================================================

    @Test
    void getSubscriptionPlan_shouldReturnPlan() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        String result = chatService.getSubscriptionPlan(chatId);

        assertEquals("FREE", result);
    }

    @Test
    void getChatCircumstances_shouldReturnCircumstances() {
        mockAuthAsUser();
        when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

        String result = chatService.getChatCircumstances(chatId);

        assertEquals("ACTIVE", result);
    }

    // =========================================================
    // archived chats
    // =========================================================

    @Test
    void getAllArchivedChatsByUserId_shouldReturnArchivedChats() {
        mockAuthAsUser();
        chat.setArchived(true);
        when(chatRepository.findAllByUserIdAndIsArchivedTrue(userId)).thenReturn(List.of(chat));

        List<ChatDTO> result = chatService.getAllArchivedChatsByUserId(userId);

        assertEquals(1, result.size());
    }
}
