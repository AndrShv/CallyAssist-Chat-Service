package com.example.project.clients;


import com.example.project.config.FeignConfig;
import com.example.project.dto.AiRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ai-service", url = "${AI_SERVICE_URL}", configuration = FeignConfig.class)
public interface AiServiceClient {


        @PostMapping("/api/ai/process")
        String generateReply(@RequestBody AiRequest request);
}
