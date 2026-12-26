package com.finguard.api.kafka.event;

import com.finguard.api.domain.FraudRuleType;
import com.finguard.api.domain.RiskLevel;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record FraudAssessedEvent(

        UUID eventId,

        UUID assessmentId,

        UUID transactionId,

        Integer riskScore,

        RiskLevel riskLevel,

        Set<FraudRuleType> triggeredRules,

        Instant occurredAt

) {
}