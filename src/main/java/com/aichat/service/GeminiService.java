package com.aichat.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class GeminiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);
 
    private final RestTemplate restTemplate;

    public GeminiService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Value("${groq.api.key}")
    private String apiKey;

    @Value("${groq.api.url}")
    private String apiUrl;

    @Value("${groq.model}")
    private String model;

    @Value("${groq.response.max-length:2000}")
    private int maxResponseLength;

    public String generateResponse(String userMessage) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            // Build request body in OpenAI format (Groq is OpenAI compatible)
            Map<String, Object> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", userMessage);

            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("messages", List.of(message));
            body.put("max_tokens", 1024);
            body.put("temperature", 0.7);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, entity, Map.class);

            return parseGroqResponse(response.getBody());

        } catch (Exception e) {
            log.error("Groq API error: {}", e.getMessage(), e);
            return "[AI_BOT] Sorry, I could not process your request right now.";
        }
    }

    @SuppressWarnings("unchecked")
    private String parseGroqResponse(Map<String, Object> body) {
        if (body == null) return "[AI_BOT] Empty response.";
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) body.get("choices");
            if (choices == null || choices.isEmpty()) return "[AI_BOT] No response generated.";

            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            String text = (String) message.get("content");

            if (text == null || text.isBlank()) return "[AI_BOT] Empty response.";
            if (text.length() > maxResponseLength) text = text.substring(0, maxResponseLength) + "...";

            return text.trim();

        } catch (Exception e) {
            log.error("Groq parse error: {}", e.getMessage());
            return "[AI_BOT] Failed to parse response.";
        }
    }
}
