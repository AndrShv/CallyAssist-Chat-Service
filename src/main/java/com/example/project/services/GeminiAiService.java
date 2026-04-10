package com.example.project.services;

import com.example.project.interfaces.AiService;
import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class GeminiAiService implements AiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.model:gemini-2.5-flash}")
    private String model;

    @Value("${gemini.system.prompt:Ты голосовой ассистент Cally. Отвечай кратко и по делу на русском языке.}")
    private String systemPrompt;

    private Client client;

    @PostConstruct
    public void init() {
        this.client = Client.builder()
                .apiKey(apiKey)
                .build();

        log.info("Gemini client initialized with model={}", model);
    }

    @Override
    @Retryable(
            retryFor = { com.google.genai.errors.ServerException.class },
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000)
    )
    public String generateReply(String userMessage) {
        log.info("Sending message to Gemini: {}", userMessage);

        try {
            String fullPrompt = systemPrompt + "\n\nПользователь: " + userMessage;

            GenerateContentResponse response =
                    client.models.generateContent(model, fullPrompt, null);

            String reply = response.text();

            log.info("Gemini reply: {}", reply);
            return reply != null && !reply.isBlank()
                    ? reply
                    : "ИИ не дал ответа.";

        } catch (Exception e) {
            log.error("Gemini API error: {}", e.getMessage(), e);
            return "Извини, произошла ошибка при обращении к ИИ. Попробуй ещё раз.";
        }
    }
}