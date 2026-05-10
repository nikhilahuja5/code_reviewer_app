package com.code_reviewer.demo.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class EmbeddingService {

    private final String apiKey;
    private final WebClient webClient;

    public EmbeddingService(WebClient webClient,
                            @Value("${code-review-service.api.key}") String apiKey){
        this.webClient = webClient;
        this.apiKey = apiKey;
    }

    public Mono<List<Double>> getEmbeddings(String text) {
        log.info("Requesting embeddings for text of length: {}", text.length());

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model","models/gemini-embedding-2");
        requestBody.put("content",Map.of("parts" , List.of(Map.of("text",text))));

        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/models/gemini-embedding-2:embedContent")
                        .queryParam("key",apiKey)
                        .build())
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    if(response.containsKey(("embedding"))) {
                        Map<String, Object> embeddingData = (Map<String, Object>) response.get("embedding");
                        return (List<Double>) embeddingData.get("values");
                    }
                    log.warn("No embedding data in response");
                    return Collections.<Double>emptyList();
                })
                .doOnError(ex -> log.error("Embedding request failed: {}", ex.getMessage()));
    }

}
