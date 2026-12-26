package com.finguard.api.kafka.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionCreatedEvent(

        UUID eventId,

        UUID transactionId,

        UUID accountId,

        BigDecimal amount,

        String currency,

        String status,

        Instant occurredAt

) {
}