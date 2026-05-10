package com.code_reviewer.demo.service;

import com.code_reviewer.demo.dto.ReviewRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class CodeReviewService {

    private final WebClient webClient;
    private final String apiKey;
    private final EmbeddingService embeddingService;
    private final InMemoryVectorStore vectorStore;

    public CodeReviewService(WebClient webClient,
                             @Value("${code-review-service.api.key}") String apiKey,
                             EmbeddingService embeddingService,
                             InMemoryVectorStore vectorStore) {
        this.webClient = webClient;
        this.apiKey = apiKey;
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
    }

    public Mono<String> reviewCode(ReviewRequest request) {
        if (apiKey == null || apiKey.isBlank()) {
            return Mono.error(new IllegalStateException(
                    "Missing API key configuration. Set CODE_REVIEW_SERVICE_API_KEY or create application-local.properties."
            ));
        }

        String language = request.getLanguage() == null || request.getLanguage().isBlank()
                ? "the provided language"
                : request.getLanguage();


        return embeddingService.getEmbeddings(request.getCode())
                        .map(codeVector -> vectorStore.findTopK(codeVector,3))
                                .flatMap(releventStandards ->
                                        callGemini(request.getCode(),language,releventStandards)
                                );
    }

    private Mono<String> callGemini(String code,String language,List<String>releventStandrds){

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", buildPrompt(code,language,releventStandrds))))
                )
        );

        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/models/gemini-2.5-flash:generateContent")
                        .queryParam("key", apiKey)
                        .build())
                .bodyValue(requestBody)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError,response ->
                        response.bodyToMono(String.class)
                                .flatMap(body -> {
                                    log.error("Gemini API Client error : {}",body);
                                    return Mono.error(new RuntimeException("AI model rejected the request: " + body));
                                }))
                .onStatus(HttpStatusCode::is5xxServerError,response -> {
                    log.error("Gemini API server error, status: {}", response.statusCode());
                    return Mono.error(new RuntimeException("AI model is temporarily unavailable."));
                })
                .bodyToMono(JsonNode.class)
                .map(this::extractReviewText)
                .doOnSuccess(result -> log.info("Code review completed successfully"))
                .doOnError(ex -> log.error("Code review failed: {}", ex.getMessage()));
    }




    private String buildPrompt(String code, String language,List<String> relevantStandards) {
        StringBuilder standards = new StringBuilder();
        for (int i = 0; i < relevantStandards.size(); i++) {
            standards.append(i + 1).append(". ").append(relevantStandards.get(i)).append("\n");
        }


        return """
          Act as an expert Senior Software Engineer and Code Auditor.

          **STRICT PRE-CONDITION:**
          Verify the code is written in %s.
          If not, respond ONLY with: "ERROR: Language Mismatch. The provided code is not %s."

          **CODING STANDARDS TO ENFORCE:**
          %s

          [Input Language]: %s
          [Code to Audit]:
          %s

          ### 1) What is wrong in the code
          - Identify bugs, logic errors, and violations of the standards listed above.
          - Explain why each issue is a problem.

          ### 2) What is the correct way to write it
          Provide the fully corrected version in %s, following the standards above.
          """.formatted(language, language, standards.toString(), language, code, language);
    }

    private String extractReviewText(JsonNode response) {
        JsonNode parts = response.path("candidates").path(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            log.warn("Gemini response had no content parts");
            return "No review content was returned by the model.";
        }

        StringBuilder builder = new StringBuilder();
        for (JsonNode part : parts) {
            String text = part.path("text").textValue();
            if (text != null && !text.isBlank()) {
                if (!builder.isEmpty()) {
                    builder.append(System.lineSeparator()).append(System.lineSeparator());
                }
                builder.append(text.trim());
            }
        }

        return builder.isEmpty() ? "No review content was returned by the model." : builder.toString();
    }
}
