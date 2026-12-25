package com.finguard.api.repository;

import com.finguard.api.domain.FraudAssessment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FraudAssessmentRepository
        extends JpaRepository<FraudAssessment, UUID> {

    List<FraudAssessment> findByTransactionIdOrderByAssessedAtDesc(
            UUID transactionId
    );

    Optional<FraudAssessment> findFirstByTransactionIdOrderByAssessedAtDesc(
            UUID transactionId
    );

}