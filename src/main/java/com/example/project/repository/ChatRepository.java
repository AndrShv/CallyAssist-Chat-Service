package com.example.project.repository;

import com.example.project.entity.Chat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


@Repository
public interface ChatRepository extends JpaRepository<Chat, UUID> {

    Optional<Chat> findByUserId(UUID userId);

    List<Chat> findAllByUserId(UUID userId);

    List<Chat> findAllByUserIdAndIsArchivedTrue(UUID userId);
}