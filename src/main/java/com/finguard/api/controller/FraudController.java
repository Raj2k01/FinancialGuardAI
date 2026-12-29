package com.finguard.api.controller;

import com.finguard.api.service.FraudDetectionService;

import com.finguard.api.web.FraudAssessmentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/fraud")
public class FraudController {

    private final FraudDetectionService fraudDetectionService;

    public FraudController(
            FraudDetectionService fraudDetectionService
    ) {
        this.fraudDetectionService = fraudDetectionService;
    }

    @PostMapping("/assess/{transactionId}")
    @ResponseStatus(HttpStatus.CREATED)
    public FraudAssessmentResponse assessTransaction(
            @PathVariable UUID transactionId
    ) {
        return fraudDetectionService.assessTransaction(transactionId);
    }

    @GetMapping("/assessments/{transactionId}/latest")
    public FraudAssessmentResponse getLatestAssessment(
            @PathVariable UUID transactionId
    ) {
        return fraudDetectionService.getLatestAssessment(transactionId);
    }

    @GetMapping("/assessments/{transactionId}/history")
    public List<FraudAssessmentResponse> getAssessmentHistory(
            @PathVariable UUID transactionId
    ) {
        return fraudDetectionService.getAssessmentHistory(transactionId);
    }
}