package com.code_reviewer.demo.service;

import com.code_reviewer.demo.dto.ReviewRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
public class CodeReviewService {

    private final WebClient webClient;

    @Value("${code-review-service.api.key}") // Store your key in application.properties
    private String apiKey;
    public CodeReviewService(WebClient webClient) {
        this.webClient = webClient;
    }

    public Mono<String> reviewCode(ReviewRequest request) {
        String prompt = """
                You are a senior engineer.
        
                Review the following code in C++ and return:
                1. Syntax errors
                2. Logical errors
                3. Performance issues
                4. Security issues
                5. Suggested fixes

        Code:
        """ + request.getCode();

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                )
        );


        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/models/gemini-2.5-flash:generateContent")
                        .queryParam("key", apiKey) // Use the API key here
                        .build())
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class);
    }
}
