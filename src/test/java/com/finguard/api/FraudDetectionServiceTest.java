package com.finguard.api;

import com.finguard.api.domain.*;
import com.finguard.api.repository.*;
import com.finguard.api.service.FraudDetectionService;
import com.finguard.api.web.FraudAssessmentResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FraudDetectionServiceTest {

    private TransferRepository transferRepository;

    private FraudAssessmentRepository assessmentRepository;

    private FraudDetectionService fraudDetectionService;

    @BeforeEach
    void setUp() {

        transferRepository = mock(TransferRepository.class);

        assessmentRepository = mock(FraudAssessmentRepository.class);

        fraudDetectionService = new FraudDetectionService(
                transferRepository,
                assessmentRepository
        );

        when(assessmentRepository.save(any(FraudAssessment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private FraudAssessmentResponse assess(
            String amount,
            Duration accountAge,
            long transactionCount
    ) {

        Account account = mock(Account.class);

        UUID accountId = UUID.randomUUID();

        when(account.getId()).thenReturn(accountId);

        when(account.getCurrency()).thenReturn("INR");

        when(account.getCreatedAt())
                .thenReturn(Instant.now().minus(accountAge));

        Transfer transaction = new Transfer(
                account,
                UUID.randomUUID().toString(),
                new BigDecimal(amount),
                "ACC999"
        );

        when(transferRepository.findById(transaction.getId()))
                .thenReturn(Optional.of(transaction));

        when(transferRepository.countTransactionsWithinWindow(
                eq(accountId),
                any(Instant.class),
                any(Instant.class)
        )).thenReturn(transactionCount);

        return fraudDetectionService.assessTransaction(
                transaction.getId()
        );
    }

    @Test
    void lowAmountOldAccountLowVelocity() {

        FraudAssessmentResponse result = assess(
                "5000.00",
                Duration.ofDays(5),
                1
        );

        assertEquals(0, result.riskScore());
        assertEquals(RiskLevel.LOW, result.riskLevel());
        assertTrue(result.triggeredRules().isEmpty());
    }

    @Test
    void highAmountOldAccount() {

        FraudAssessmentResponse result = assess(
                "75000.00",
                Duration.ofDays(5),
                1
        );

        assertEquals(40, result.riskScore());
        assertEquals(RiskLevel.MEDIUM, result.riskLevel());

        assertTrue(result.triggeredRules()
                .contains(FraudRuleType.HIGH_AMOUNT));
    }

    @Test
    void veryHighAmountOldAccount() {

        FraudAssessmentResponse result = assess(
                "150000.00",
                Duration.ofDays(5),
                1
        );

        assertEquals(60, result.riskScore());
        assertEquals(RiskLevel.HIGH, result.riskLevel());

        assertTrue(result.triggeredRules()
                .contains(FraudRuleType.VERY_HIGH_AMOUNT));
    }

    @Test
    void newAccountWithHighAmount() {

        FraudAssessmentResponse result = assess(
                "75000.00",
                Duration.ofHours(2),
                1
        );

        assertEquals(60, result.riskScore());
        assertEquals(RiskLevel.HIGH, result.riskLevel());

        assertTrue(result.triggeredRules()
                .contains(FraudRuleType.NEW_ACCOUNT));

        assertTrue(result.triggeredRules()
                .contains(FraudRuleType.HIGH_AMOUNT));
    }

    @Test
    void highVelocityTriggersRule() {

        FraudAssessmentResponse result = assess(
                "5000.00",
                Duration.ofDays(5),
                6
        );

        assertEquals(30, result.riskScore());
        assertEquals(RiskLevel.MEDIUM, result.riskLevel());

        assertTrue(result.triggeredRules()
                .contains(FraudRuleType.HIGH_VELOCITY));
    }

    @Test
    void exactlyFiveTransactionsDoesNotTriggerVelocity() {

        FraudAssessmentResponse result = assess(
                "5000.00",
                Duration.ofDays(5),
                5
        );

        assertEquals(0, result.riskScore());

        assertFalse(result.triggeredRules()
                .contains(FraudRuleType.HIGH_VELOCITY));
    }

    @Test
    void combinedRulesCalculateCorrectScore() {

        FraudAssessmentResponse result = assess(
                "75000.00",
                Duration.ofHours(2),
                7
        );

        assertEquals(90, result.riskScore());
        assertEquals(RiskLevel.HIGH, result.riskLevel());

        assertEquals(3, result.triggeredRules().size());
    }

    @Test
    void riskScoreIsCappedAt100() {

        FraudAssessmentResponse result = assess(
                "150000.00",
                Duration.ofHours(2),
                7
        );

        assertEquals(100, result.riskScore());
        assertEquals(RiskLevel.HIGH, result.riskLevel());

        assertEquals(3, result.triggeredRules().size());
    }

    @Test
    void exactlyFiftyThousandDoesNotTriggerAmountRule() {

        FraudAssessmentResponse result = assess(
                "50000.00",
                Duration.ofDays(5),
                1
        );

        assertEquals(0, result.riskScore());
    }

    @Test
    void exactlyOneLakhTriggersHighAmountOnly() {

        FraudAssessmentResponse result = assess(
                "100000.00",
                Duration.ofDays(5),
                1
        );

        assertEquals(40, result.riskScore());

        assertTrue(result.triggeredRules()
                .contains(FraudRuleType.HIGH_AMOUNT));

        assertFalse(result.triggeredRules()
                .contains(FraudRuleType.VERY_HIGH_AMOUNT));
    }
}