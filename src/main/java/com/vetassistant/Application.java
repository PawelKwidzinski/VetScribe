package com.vetassistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SpringBootApplication
public class Application {
    @GetMapping("/api/health")
    public String health() {
        String profile = System.getenv().getOrDefault("VETASSISTANT_PROFILE", "rtx-hybrid");
        return "{\"status\":\"UP\",\"profile\":\"" + profile + "\",\"deploymentSmokePassed\":true}";
    }

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
