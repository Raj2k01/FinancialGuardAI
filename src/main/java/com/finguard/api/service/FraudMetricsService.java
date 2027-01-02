package com.finguard.api.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class FraudMetricsService {

    private final Map<String, Counter> assessmentCounters;

    public FraudMetricsService(MeterRegistry meterRegistry) {

        // Register counters during application startup.

        this.assessmentCounters = Map.of(
                "LOW", createCounter(meterRegistry, "LOW"),
                "MEDIUM", createCounter(meterRegistry, "MEDIUM"),
                "HIGH", createCounter(meterRegistry, "HIGH")
        );
    }

    private Counter createCounter(
            MeterRegistry meterRegistry,
            String riskLevel
    ) {

        return Counter.builder("finguard.fraud.assessments")
                .description("Total completed fraud assessments")
                .tag("risk_level", riskLevel)
                .register(meterRegistry);
    }

    public void recordFraudAssessment(String riskLevel) {

        Counter counter = assessmentCounters.get(riskLevel);

        if (counter == null) {
            throw new IllegalArgumentException(
                    "Unknown fraud risk level: " + riskLevel
            );
        }

        counter.increment();
    }
}