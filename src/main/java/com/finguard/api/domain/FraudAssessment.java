package com.finguard.api.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(
        name = "fraud_assessments",
        indexes = {
                @Index(
                        name = "idx_fraud_assessment_transaction",
                        columnList = "transaction_id"
                )
        }
)
public class FraudAssessment {

    @Id
    @Column(nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "transaction_id",
            nullable = false
    )
    private Transfer transaction;

    @Column(
            name = "risk_score",
            nullable = false
    )
    private Integer riskScore;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "risk_level",
            nullable = false,
            length = 20
    )
    private RiskLevel riskLevel;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "fraud_assessment_rules",
            joinColumns = @JoinColumn(name = "assessment_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(
            name = "rule_type",
            nullable = false,
            length = 50
    )
    private Set<FraudRuleType> triggeredRules = new HashSet<>();

    @Column(
            name = "assessed_at",
            nullable = false
    )
    private Instant assessedAt;

    protected FraudAssessment() {
    }

    public FraudAssessment(
            Transfer transaction,
            Integer riskScore,
            RiskLevel riskLevel,
            Set<FraudRuleType> triggeredRules
    ) {

        this.id = UUID.randomUUID();

        this.transaction = transaction;

        this.riskScore = riskScore;

        this.riskLevel = riskLevel;

        this.triggeredRules = new HashSet<>(triggeredRules);

        this.assessedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Transfer getTransaction() {
        return transaction;
    }

    public Integer getRiskScore() {
        return riskScore;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public Set<FraudRuleType> getTriggeredRules() {
        return Set.copyOf(triggeredRules);
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }
}