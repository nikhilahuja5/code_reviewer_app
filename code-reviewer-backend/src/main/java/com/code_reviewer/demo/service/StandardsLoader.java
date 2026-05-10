package com.code_reviewer.demo.service;

import com.code_reviewer.demo.model.StandardDocument;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class StandardsLoader {

    private final EmbeddingService embeddingService;
    private final InMemoryVectorStore vectorStore;

    public StandardsLoader(EmbeddingService embeddingService, InMemoryVectorStore vectorStore) {
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void loadStandards() throws IOException {
        log.info("Loading coding standards into vector store...");

        ClassPathResource resource = new ClassPathResource("coding-standards.txt");
        String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        List<String> standards = Arrays.stream(content.split("\\r?\\n\\r?\\n"))
                .map(String::trim)
                .filter(chunk -> !chunk.isBlank())
                .filter(chunk -> !chunk.matches("\\d+\\..*:"))  // skip section headers like "1. Java & Spring Boot:"
                .toList();

        for (String standard : standards) {
            List<Double> embeddings = embeddingService.getEmbeddings(standard)
                    .onErrorReturn(Collections.emptyList())
                    .block();
            if (embeddings != null && !embeddings.isEmpty()) {
                vectorStore.save(new StandardDocument(standard, embeddings));
                log.info("Embedded standard: {}...", standard.substring(0, Math.min(50, standard.length())));
            }
        }

        log.info("Finished loading standards into vector store");
    }
}
