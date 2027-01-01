package com.finguard.api.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.stereotype.Service;

@Service
public class KafkaMetricsService {

    private final MeterRegistry meterRegistry;

    public KafkaMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordEventProcessed(String eventType) {

        Counter.builder("finguard.kafka.events.processed")
                .description("Successfully processed Kafka events")
                .tag("event_type", eventType)
                .register(meterRegistry)
                .increment();
    }

    public void recordDuplicateEvent(String eventType) {

        Counter.builder("finguard.kafka.events.duplicates")
                .description("Duplicate Kafka events skipped")
                .tag("event_type", eventType)
                .register(meterRegistry)
                .increment();
    }

    public void recordDeadLetterEvent() {

        Counter.builder("finguard.kafka.events.deadletter")
                .description("Kafka events received by the DLT handler")
                .register(meterRegistry)
                .increment();
    }
}