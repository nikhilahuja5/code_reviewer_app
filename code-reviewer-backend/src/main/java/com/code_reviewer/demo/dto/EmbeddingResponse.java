package com.code_reviewer.demo.dto;

import java.util.List;

public class EmbeddingResponse {

    public static class GeminiResponse {
        public Embedding embedding;
    }

    public static class Embedding {
        public List<Double> values;
    }
}
