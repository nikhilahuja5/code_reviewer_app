package com.code_reviewer.demo.service;

import com.code_reviewer.demo.model.StandardDocument;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class InMemoryVectorStore {

    private final List<StandardDocument> store = new ArrayList<>();

    public  void save(StandardDocument doc){
        store.add(doc);
    }

    public List<String> findTopK(List<Double> queryVector,int k){
        return store.stream()
                .sorted(Comparator.comparingDouble(
                        doc -> -cosineSimilarity(queryVector,doc.getEmbeddings())
                ))
                .limit(k)
                .map(StandardDocument::getText)
                .collect(Collectors.toList());
    }

    private double cosineSimilarity(List<Double> a,List<Double> b){
        double dot = 0, normA = 0,normB = 0;
        for(int i = 0; i < a.size(); i++){
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        return dot/(Math.sqrt(normA) * Math.sqrt(normB));
    }
}
