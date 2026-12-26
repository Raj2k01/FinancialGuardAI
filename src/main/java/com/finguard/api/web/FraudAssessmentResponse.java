package com.finguard.api.web;

import com.finguard.api.domain.*;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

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
