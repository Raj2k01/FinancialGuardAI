package com.finguard.api;

import com.finguard.api.domain.*;
import com.finguard.api.repository.*;
import com.finguard.api.service.FraudMetricsService;
import com.finguard.api.web.FraudAssessmentResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class FraudDetectionService {

    private final TransferRepository transferRepository;
    private final FraudAssessmentRepository assessmentRepository;
    private final FraudMetricsService fraudMetricsService;

    // ==========================================
    // FRAUD RULE CONFIGURATION
    // ==========================================

    private static final BigDecimal HIGH_AMOUNT_THRESHOLD =
            new BigDecimal("50000.00");

    private static final BigDecimal VERY_HIGH_AMOUNT_THRESHOLD =
            new BigDecimal("100000.00");

    private static final Duration NEW_ACCOUNT_THRESHOLD =
            Duration.ofHours(24);

    private static final Duration VELOCITY_WINDOW =
            Duration.ofMinutes(10);

    private static final long VELOCITY_LIMIT = 5;

    public FraudDetectionService(
            TransferRepository transferRepository,
            FraudAssessmentRepository assessmentRepository,
            FraudMetricsService fraudMetricsService
    ) {
        this.transferRepository = transferRepository;
        this.assessmentRepository = assessmentRepository;
        this.fraudMetricsService = fraudMetricsService;
    }

    @Transactional
    public FraudAssessmentResponse assessTransaction(
            UUID transactionId
    ) {

        Transfer transaction = transferRepository
                .findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        int riskScore = 0;

        Set<FraudRuleType> triggeredRules = new HashSet<>();

        // ==========================================
        // RULE 1: AMOUNT-BASED DETECTION
        // ==========================================

        BigDecimal amount = transaction.getAmount();

        if (amount.compareTo(VERY_HIGH_AMOUNT_THRESHOLD) > 0) {

            riskScore += 60;

            triggeredRules.add(
                    FraudRuleType.VERY_HIGH_AMOUNT
            );

        } else if (amount.compareTo(HIGH_AMOUNT_THRESHOLD) > 0) {

            riskScore += 40;

            triggeredRules.add(
                    FraudRuleType.HIGH_AMOUNT
            );
        }

        // ==========================================
        // RULE 2: NEW ACCOUNT DETECTION
        // ==========================================

        Account account = transaction.getAccount();

        Instant accountCreatedAt = account.getCreatedAt();

        Instant transactionTime = transaction.getCreatedAt();

        Duration accountAge = Duration.between(
                accountCreatedAt,
                transactionTime
        );

        if (!accountAge.isNegative()
                && accountAge.compareTo(NEW_ACCOUNT_THRESHOLD) < 0) {

            riskScore += 20;

            triggeredRules.add(
                    FraudRuleType.NEW_ACCOUNT
            );
        }

        // ==========================================
        // RULE 3: TRANSACTION VELOCITY
        // ==========================================

        Instant windowStart = transactionTime.minus(
                VELOCITY_WINDOW
        );

        long transactionCount =
                transferRepository.countTransactionsWithinWindow(
                        account.getId(),
                        windowStart,
                        transactionTime
                );

        if (transactionCount > VELOCITY_LIMIT) {

            riskScore += 30;

            triggeredRules.add(
                    FraudRuleType.HIGH_VELOCITY
            );
        }

        // ==========================================
        // FINAL RISK SCORE
        // ==========================================

        riskScore = Math.min(riskScore, 100);

        RiskLevel riskLevel = determineRiskLevel(riskScore);

        // ==========================================
        // SAVE FRAUD ASSESSMENT
        // ==========================================

        FraudAssessment assessment = new FraudAssessment(
                transaction,
                riskScore,
                riskLevel,
                triggeredRules
        );

        FraudAssessment savedAssessment =
                assessmentRepository.save(assessment);

        // ==========================================
        // NEW: RECORD METRICS AFTER COMMIT
        // ==========================================

        String riskLevelName =
                savedAssessment.getRiskLevel().name();

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        fraudMetricsService.recordFraudAssessment(
                                riskLevelName
                        );
                    }
                }
        );

        // ==========================================
        // RETURN RESPONSE
        // ==========================================

        return FraudAssessmentResponse.from(savedAssessment);
    }

    // ==========================================
    // DETERMINE RISK LEVEL
    // ==========================================

    private RiskLevel determineRiskLevel(int score) {

        if (score >= 60) {
            return RiskLevel.HIGH;
        }

        if (score >= 30) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }

    // ==========================================
    // GET LATEST ASSESSMENT
    // ==========================================

    @Transactional(readOnly = true)
    public FraudAssessmentResponse getLatestAssessment(
            UUID transactionId
    ) {

        FraudAssessment assessment = assessmentRepository
                .findFirstByTransactionIdOrderByAssessedAtDesc(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Fraud assessment not found"
                ));

        return FraudAssessmentResponse.from(assessment);
    }

    // ==========================================
    // GET ASSESSMENT HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<FraudAssessmentResponse> getAssessmentHistory(
            UUID transactionId
    ) {

        return assessmentRepository
                .findByTransactionIdOrderByAssessedAtDesc(transactionId)
                .stream()
                .map(FraudAssessmentResponse::from)
                .toList();
    }
}