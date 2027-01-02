package com.finguard.api.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class KafkaMetricsService {

    private final Map<String, Counter> processedCounters;
    private final Map<String, Counter> duplicateCounters;
    private final Counter deadLetterCounter;

    public KafkaMetricsService(MeterRegistry meterRegistry) {

        // ==========================================
        // PROCESSED EVENT COUNTERS
        // ==========================================

        this.processedCounters = Map.of(
                "transaction",
                createCounter(
                        meterRegistry,
                        "finguard.kafka.events.processed",
                        "Successfully processed Kafka events",
                        "transaction"
                ),

                "fraud",
                createCounter(
                        meterRegistry,
                        "finguard.kafka.events.processed",
                        "Successfully processed Kafka events",
                        "fraud"
                )
        );

        // ==========================================
        // DUPLICATE EVENT COUNTERS
        // ==========================================

        this.duplicateCounters = Map.of(
                "transaction",
                createCounter(
                        meterRegistry,
                        "finguard.kafka.events.duplicates",
                        "Duplicate Kafka events skipped",
                        "transaction"
                ),

                "fraud",
                createCounter(
                        meterRegistry,
                        "finguard.kafka.events.duplicates",
                        "Duplicate Kafka events skipped",
                        "fraud"
                )
        );

        // ==========================================
        // DEAD-LETTER COUNTER
        // ==========================================

        this.deadLetterCounter =
                Counter.builder("finguard.kafka.events.deadletter")
                        .description("Kafka events received by DLT handler")
                        .register(meterRegistry);
    }

    private Counter createCounter(
            MeterRegistry meterRegistry,
            String metricName,
            String description,
            String eventType
    ) {

        return Counter.builder(metricName)
                .description(description)
                .tag("event_type", eventType)
                .register(meterRegistry);
    }

    // ==========================================
    // RECORD SUCCESSFUL EVENT
    // ==========================================

    public void recordEventProcessed(String eventType) {

        Counter counter = processedCounters.get(eventType);

        if (counter == null) {
            throw new IllegalArgumentException(
                    "Unknown Kafka event type: " + eventType
            );
        }

        counter.increment();
    }

    // ==========================================
    // RECORD DUPLICATE EVENT
    // ==========================================

    public void recordDuplicateEvent(String eventType) {

        Counter counter = duplicateCounters.get(eventType);

        if (counter == null) {
            throw new IllegalArgumentException(
                    "Unknown Kafka event type: " + eventType
            );
        }

        counter.increment();
    }

    // ==========================================
    // RECORD DEAD-LETTER EVENT
    // ==========================================

    public void recordDeadLetterEvent() {

        deadLetterCounter.increment();
    }
}