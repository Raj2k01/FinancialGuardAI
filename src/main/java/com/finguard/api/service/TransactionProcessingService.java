package com.finguard.api.service;

import com.finguard.api.kafka.event.*;

import com.finguard.api.repository.FraudAssessmentRepository;

import com.finguard.api.web.ApiDtos.CreateTransfer;
import com.finguard.api.web.ApiDtos.TransferView;
import com.finguard.api.web.FraudAssessmentResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class TransactionProcessingService {

    private final BankingService bankingService;

    private final FraudDetectionService fraudDetectionService;

    private final FraudAssessmentRepository assessmentRepository;

    private final OutboxService outboxService;

    public TransactionProcessingService(
            BankingService bankingService,
            FraudDetectionService fraudDetectionService,
            FraudAssessmentRepository assessmentRepository,
            OutboxService outboxService
    ) {
        this.bankingService = bankingService;
        this.fraudDetectionService = fraudDetectionService;
        this.assessmentRepository = assessmentRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public TransactionProcessingResponse createAndAssess(
            String idempotencyKey,
            CreateTransfer request
    ) {

        TransferView transaction =
                bankingService.createTransfer(
                        idempotencyKey,
                        request
                );

        var existingAssessment =
                assessmentRepository
                        .findFirstByTransactionIdOrderByAssessedAtDesc(
                                transaction.id()
                        );

        if (existingAssessment.isPresent()) {

            return new TransactionProcessingResponse(
                    transaction,
                    FraudAssessmentResponse.from(
                            existingAssessment.get()
                    )
            );
        }

        FraudAssessmentResponse assessment =
                fraudDetectionService.assessTransaction(
                        transaction.id()
                );

        // Transaction created event
        UUID transactionEventId = UUID.randomUUID();

        TransactionCreatedEvent transactionEvent =
                new TransactionCreatedEvent(
                        transactionEventId,
                        transaction.id(),
                        transaction.accountId(),
                        transaction.amount(),
                        transaction.currency(),
                        transaction.status().name(),
                        Instant.now()
                );

        outboxService.saveEvent(
                transactionEventId,
                transaction.id(),
                "TRANSACTION_CREATED",
                "finguard.transaction.created.v1",
                transaction.accountId().toString(),
                transactionEvent
        );

        // Fraud assessed event
        UUID fraudEventId = UUID.randomUUID();

        FraudAssessedEvent fraudEvent =
                new FraudAssessedEvent(
                        fraudEventId,
                        assessment.assessmentId(),
                        transaction.id(),
                        assessment.riskScore(),
                        assessment.riskLevel(),
                        assessment.triggeredRules(),
                        Instant.now()
                );

        outboxService.saveEvent(
                fraudEventId,
                transaction.id(),
                "FRAUD_ASSESSED",
                "finguard.fraud.assessed.v1",
                transaction.accountId().toString(),
                fraudEvent
        );

        return new TransactionProcessingResponse(
                transaction,
                assessment
        );
    }

    public record TransactionProcessingResponse(
            TransferView transaction,
            FraudAssessmentResponse fraudAssessment
    ) {
    }
}