package com.code_reviewer.demo.controller;

import com.code_reviewer.demo.dto.ReviewRequest;
import com.code_reviewer.demo.dto.ReviewResponse;
import com.code_reviewer.demo.service.CodeReviewService;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/review")
public class CodeReviewController {

    private final CodeReviewService reviewService;

    public CodeReviewController(CodeReviewService codeReviewService){
        this.reviewService = codeReviewService;
    }

    @PostMapping
    public Mono<ReviewResponse> reviewCode(@Valid @RequestBody ReviewRequest request) {
        log.info("Received review request for language: {}", request.getLanguage());
        return reviewService.reviewCode(request)
                .map(ReviewResponse::new);
    }
}
