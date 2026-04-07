package com.example.project.interfaces;

import com.example.project.entity.Chat;

public interface ChatService {
    Chat createChat(ChatCreateRequestDTO request);

    void updateChat(Chat chat);

}
