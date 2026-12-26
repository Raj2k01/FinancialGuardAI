package com.finguard.api.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.finguard.api.domain.ProcessedEvent;
import com.finguard.api.kafka.event.*;
import com.finguard.api.repository.ProcessedEventRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.annotation.DltHandler;

import org.springframework.retry.annotation.Backoff;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class FinGuardEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(FinGuardEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository repository;

    public FinGuardEventConsumer(
            ObjectMapper objectMapper,
            ProcessedEventRepository repository
    ) {
        this.objectMapper = objectMapper;
        this.repository = repository;
    }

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

        if (repository.existsById(id)) {

            log.info(
                    "Duplicate transaction event skipped: {}",
                    event.eventId()
            );

            return;
        }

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
    }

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

        if (repository.existsById(id)) {

            log.info(
                    "Duplicate fraud event skipped: {}",
                    event.eventId()
            );

            return;
        }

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
    }

    @DltHandler
    public void handleDeadLetter(String message) {

        log.error(
                "Message moved to dead-letter topic: {}",
                message
        );
    }
}