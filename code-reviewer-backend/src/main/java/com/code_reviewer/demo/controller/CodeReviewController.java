package com.code_reviewer.demo.controller;

import com.code_reviewer.demo.dto.ReviewRequest;
import com.code_reviewer.demo.service.CodeReviewService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/review")
public class CodeReviewController {

    private final CodeReviewService reviewService;

    public CodeReviewController(CodeReviewService codeReviewService){
        this.reviewService = codeReviewService;
    }

    @PostMapping
    public Mono<String> reviewCode(@RequestBody ReviewRequest request) {
        return reviewService.reviewCode(request);
    }
}
