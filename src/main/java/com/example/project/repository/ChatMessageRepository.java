package com.example.project.repository;


import com.example.project.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
    List<ChatMessage> findAllByChat_IdOrderByCreatedAtAsc(UUID chatId);
    long countByChat_Id(UUID chatId);


}
