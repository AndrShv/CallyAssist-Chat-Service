package com.example.project.interfaces;

import com.example.project.dto.ChatDTO;
import com.example.project.entity.Chat;

public interface ChatService {
    Chat createChat(ChatDTO request);

    void updateChat(ChatDTO chatDTO);

    void deleteChat(ChatDTO chatDTO);



}
