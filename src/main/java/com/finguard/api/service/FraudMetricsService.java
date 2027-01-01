package com.finguard.api.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.stereotype.Service;

@Service
public class FraudMetricsService {

    private final MeterRegistry meterRegistry;

    public FraudMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordFraudAssessment(String riskLevel) {

        Counter.builder("finguard.fraud.assessments")
                .description("Total completed fraud assessments")
                .tag("risk_level", riskLevel)
                .register(meterRegistry)
                .increment();
    }
}