package com.finguard.api.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.finguard.api.domain.ProcessedEvent;
import com.finguard.api.kafka.event.*;
import com.finguard.api.repository.ProcessedEventRepository;
import com.finguard.api.service.KafkaMetricsService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.annotation.DltHandler;

import org.springframework.retry.annotation.Backoff;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class FinGuardEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(FinGuardEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository repository;
    private final KafkaMetricsService kafkaMetricsService;

    public FinGuardEventConsumer(
            ObjectMapper objectMapper,
            ProcessedEventRepository repository,
            KafkaMetricsService kafkaMetricsService
    ) {
        this.objectMapper = objectMapper;
        this.repository = repository;
        this.kafkaMetricsService = kafkaMetricsService;
    }

    // ==========================================
    // 1. TRANSACTION EVENT CONSUMER
    // ==========================================

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 2000)
    )
    @KafkaListener(
            topics = "finguard.transaction.created.v1",
            groupId = "finguard-transaction-consumer"
    )
    @Transactional
    public void consumeTransaction(String message) throws Exception {

        TransactionCreatedEvent event =
                objectMapper.readValue(
                        message,
                        TransactionCreatedEvent.class
                );

        ProcessedEvent.ProcessedEventId id =
                new ProcessedEvent.ProcessedEventId(
                        event.eventId(),
                        "transaction-consumer"
                );

        // ==========================================
        // DUPLICATE EVENT CHECK
        // ==========================================

        if (repository.existsById(id)) {

            log.info(
                    "Duplicate transaction event skipped: {}",
                    event.eventId()
            );

            kafkaMetricsService.recordDuplicateEvent(
                    "transaction"
            );

            return;
        }

        // ==========================================
        // PROCESS TRANSACTION EVENT
        // ==========================================

        log.info(
                "Transaction event received: transactionId={}, amount={}",
                event.transactionId(),
                event.amount()
        );

        repository.saveAndFlush(
                new ProcessedEvent(
                        event.eventId(),
                        "transaction-consumer"
                )
        );

        // ==========================================
        // RECORD METRIC AFTER DATABASE COMMIT
        // ==========================================

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        kafkaMetricsService.recordEventProcessed(
                                "transaction"
                        );
                    }
                }
        );
    }

    // ==========================================
    // 2. FRAUD ASSESSMENT EVENT CONSUMER
    // ==========================================

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 2000)
    )
    @KafkaListener(
            topics = "finguard.fraud.assessed.v1",
            groupId = "finguard-fraud-consumer"
    )
    @Transactional
    public void consumeFraudAssessment(String message) throws Exception {

        FraudAssessedEvent event =
                objectMapper.readValue(
                        message,
                        FraudAssessedEvent.class
                );

        ProcessedEvent.ProcessedEventId id =
                new ProcessedEvent.ProcessedEventId(
                        event.eventId(),
                        "fraud-consumer"
                );

        // ==========================================
        // DUPLICATE EVENT CHECK
        // ==========================================

        if (repository.existsById(id)) {

            log.info(
                    "Duplicate fraud event skipped: {}",
                    event.eventId()
            );

            kafkaMetricsService.recordDuplicateEvent(
                    "fraud"
            );

            return;
        }

        // ==========================================
        // PROCESS FRAUD EVENT
        // ==========================================

        log.info(
                "Fraud event received: transactionId={}, score={}, level={}",
                event.transactionId(),
                event.riskScore(),
                event.riskLevel()
        );

        repository.saveAndFlush(
                new ProcessedEvent(
                        event.eventId(),
                        "fraud-consumer"
                )
        );

        // ==========================================
        // RECORD METRIC AFTER DATABASE COMMIT
        // ==========================================

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        kafkaMetricsService.recordEventProcessed(
                                "fraud"
                        );
                    }
                }
        );
    }

    // ==========================================
    // 3. DEAD LETTER TOPIC HANDLER
    // ==========================================

    @DltHandler
    public void handleDeadLetter(String message) {

        log.error(
                "Message moved to dead-letter topic: {}",
                message
        );

        kafkaMetricsService.recordDeadLetterEvent();
    }
}