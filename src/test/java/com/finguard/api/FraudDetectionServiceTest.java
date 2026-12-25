package com.finguard.api;

import com.finguard.api.domain.*;
import com.finguard.api.repository.*;
import com.finguard.api.service.FraudDetectionService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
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

    private FraudAssessment assessAmount(String amount) {

        Account account = new Account(
                "ACC100",
                "Rajasekar",
                "INR"
        );

        Transfer transaction = new Transfer(
                account,
                UUID.randomUUID().toString(),
                new BigDecimal(amount),
                "ACC999"
        );

        when(transferRepository.findById(transaction.getId()))
                .thenReturn(Optional.of(transaction));

        return fraudDetectionService.assessTransaction(transaction.getId());
    }

    @Test
    void lowAmountShouldHaveLowRisk() {

        FraudAssessment assessment = assessAmount("5000.00");

        assertEquals(0, assessment.getRiskScore());
        assertEquals(RiskLevel.LOW, assessment.getRiskLevel());
        assertTrue(assessment.getTriggeredRules().isEmpty());
    }

    @Test
    void highAmountShouldHaveMediumRisk() {

        FraudAssessment assessment = assessAmount("75000.00");

        assertEquals(40, assessment.getRiskScore());
        assertEquals(RiskLevel.MEDIUM, assessment.getRiskLevel());

        assertTrue(
                assessment.getTriggeredRules()
                        .contains(FraudRuleType.HIGH_AMOUNT)
        );
    }

    @Test
    void veryHighAmountShouldHaveHighRisk() {

        FraudAssessment assessment = assessAmount("150000.00");

        assertEquals(60, assessment.getRiskScore());
        assertEquals(RiskLevel.HIGH, assessment.getRiskLevel());

        assertTrue(
                assessment.getTriggeredRules()
                        .contains(FraudRuleType.VERY_HIGH_AMOUNT)
        );
    }

    @Test
    void exactlyFiftyThousandShouldBeLowRisk() {

        FraudAssessment assessment = assessAmount("50000.00");

        assertEquals(0, assessment.getRiskScore());
        assertEquals(RiskLevel.LOW, assessment.getRiskLevel());
    }

    @Test
    void exactlyOneLakhShouldBeMediumRisk() {

        FraudAssessment assessment = assessAmount("100000.00");

        assertEquals(40, assessment.getRiskScore());
        assertEquals(RiskLevel.MEDIUM, assessment.getRiskLevel());
    }
}