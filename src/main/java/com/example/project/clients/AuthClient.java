package com.example.project.clients;



import com.example.project.config.FeignClientInterceptor;
import com.example.project.dto.UserResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "auth-service", url = "${AUTH_SERVICE_URL}", configuration = FeignClientInterceptor.class)
public interface AuthClient {

    @GetMapping("/api/auth/me")
    UserResponseDTO getCurrentUser();

}
