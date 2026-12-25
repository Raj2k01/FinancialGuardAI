package com.finguard.api.web;

import com.finguard.api.domain.*;
import com.finguard.api.service.FraudDetectionService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Set;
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

    // Create fraud assessment
    @PostMapping("/assess/{transactionId}")
    @ResponseStatus(HttpStatus.CREATED)
    public FraudAssessmentResponse assessTransaction(
            @PathVariable UUID transactionId
    ) {

        FraudAssessment assessment =
                fraudDetectionService.assessTransaction(transactionId);

        return FraudAssessmentResponse.from(assessment);
    }

    // Get latest fraud assessment
    @GetMapping("/assessments/{transactionId}/latest")
    public FraudAssessmentResponse getLatestAssessment(
            @PathVariable UUID transactionId
    ) {

        FraudAssessment assessment =
                fraudDetectionService.getLatestAssessment(transactionId);

        return FraudAssessmentResponse.from(assessment);
    }

    // Get assessment history
    @GetMapping("/assessments/{transactionId}/history")
    public List<FraudAssessmentResponse> getAssessmentHistory(
            @PathVariable UUID transactionId
    ) {

        return fraudDetectionService
                .getAssessmentHistory(transactionId)
                .stream()
                .map(FraudAssessmentResponse::from)
                .toList();
    }

    public record FraudAssessmentResponse(
            UUID assessmentId,
            UUID transactionId,
            Integer riskScore,
            RiskLevel riskLevel,
            Set<FraudRuleType> triggeredRules,
            Instant assessedAt
    ) {

        public static FraudAssessmentResponse from(
                FraudAssessment assessment
        ) {

            return new FraudAssessmentResponse(
                    assessment.getId(),
                    assessment.getTransaction().getId(),
                    assessment.getRiskScore(),
                    assessment.getRiskLevel(),
                    assessment.getTriggeredRules(),
                    assessment.getAssessedAt()
            );
        }
    }
}