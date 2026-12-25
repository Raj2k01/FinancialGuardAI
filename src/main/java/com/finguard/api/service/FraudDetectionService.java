package com.finguard.api.service;

import com.finguard.api.domain.*;
import com.finguard.api.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Service
public class FraudDetectionService {

    private final TransferRepository transferRepository;
    private final FraudAssessmentRepository assessmentRepository;

    private static final BigDecimal HIGH_AMOUNT_THRESHOLD =
            new BigDecimal("50000.00");

    private static final BigDecimal VERY_HIGH_AMOUNT_THRESHOLD =
            new BigDecimal("100000.00");

    public FraudDetectionService(
            TransferRepository transferRepository,
            FraudAssessmentRepository assessmentRepository
    ) {
        this.transferRepository = transferRepository;
        this.assessmentRepository = assessmentRepository;
    }

    @Transactional
    public FraudAssessment assessTransaction(UUID transactionId) {

        // Step 1: Find transaction
        Transfer transaction = transferRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        // Step 2: Initialize risk score
        int riskScore = 0;

        Set<FraudRuleType> triggeredRules = new HashSet<>();

        BigDecimal amount = transaction.getAmount();

        // Step 3: Apply amount-based fraud rules
        if (amount.compareTo(VERY_HIGH_AMOUNT_THRESHOLD) > 0) {

            riskScore += 60;

            triggeredRules.add(FraudRuleType.VERY_HIGH_AMOUNT);

        } else if (amount.compareTo(HIGH_AMOUNT_THRESHOLD) > 0) {

            riskScore += 40;

            triggeredRules.add(FraudRuleType.HIGH_AMOUNT);
        }

        // Step 4: Cap risk score at 100
        riskScore = Math.min(riskScore, 100);

        // Step 5: Determine risk level
        RiskLevel riskLevel = determineRiskLevel(riskScore);

        // Step 6: Create assessment
        FraudAssessment assessment = new FraudAssessment(
                transaction,
                riskScore,
                riskLevel,
                triggeredRules
        );

        // Step 7: Save assessment
        return assessmentRepository.save(assessment);
    }

    private RiskLevel determineRiskLevel(int riskScore) {

        if (riskScore >= 60) {
            return RiskLevel.HIGH;
        }

        if (riskScore >= 30) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }

    @Transactional(readOnly = true)
    public FraudAssessment getLatestAssessment(UUID transactionId) {

        return assessmentRepository
                .findFirstByTransactionIdOrderByAssessedAtDesc(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Fraud assessment not found"
                ));
    }

    @Transactional(readOnly = true)
    public List<FraudAssessment> getAssessmentHistory(UUID transactionId) {

        return assessmentRepository
                .findByTransactionIdOrderByAssessedAtDesc(transactionId);
    }
}