package com.example.project.clients;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.UUID;

@FeignClient(name = "ai-service", url = "${AI_SERVICE_URL}")
public interface AiServiceClient {
    
    @PostMapping("/api/ai/process")
    String generateReply(@RequestParam("message") String message,
                         @RequestParam("userId") UUID userId);
}
