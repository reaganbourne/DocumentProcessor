package com.documentprocessor.document_processor.service;

import com.documentprocessor.document_processor.model.Job;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;

@Service
public class ClaudeService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public ClaudeService(@Value("${anthropic.api.key}") String apiKey) {
        this.restClient = RestClient.builder()
                .baseUrl("https://api.anthropic.com")
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("anthropic-version", "2023-06-01")
                .defaultHeader("Content-Type", "application/json")
                .build();
        this.objectMapper = new ObjectMapper();
    }

    public String process(Job job) {
        String prompt = buildPrompt(job);

        Map<String, Object> requestBody = Map.of(
                "model", "claude-haiku-4-5-20251001",
                "max_tokens", 1024,
                "messages", List.of(
                        Map.of("role", "user", "content", prompt)
                )
        );

        try {
            String response = restClient.post()
                    .uri("/v1/messages")
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            // parse the text out of Claude's response
            var parsed = objectMapper.readTree(response);
            return parsed.get("content").get(0).get("text").asText();

        } catch (Exception e) {
            throw new RuntimeException("Claude API call failed: " + e.getMessage());
        }
    }

    private String buildPrompt(Job job) {
        return switch (job.getType()) {
            case "SUMMARIZE" -> """
                    Summarize the following text in 2-3 sentences:
                    
                    %s
                    """.formatted(job.getInputText());

            case "SENTIMENT" -> """
                    Analyze the sentiment of the following text.
                    Respond with one of: POSITIVE, NEGATIVE, or NEUTRAL
                    followed by a one sentence explanation.
                    
                    %s
                    """.formatted(job.getInputText());

            case "KEYWORD_EXTRACT" -> """
                    Extract the 5 most important keywords from the following text.
                    Return them as a comma separated list, nothing else.
                    
                    %s
                    """.formatted(job.getInputText());

            default -> throw new RuntimeException("Unknown job type: " + job.getType());
        };
    }
}