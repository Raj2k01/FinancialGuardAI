package com.finguard.api.repository;

import com.finguard.api.domain.Transfer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository
        extends JpaRepository<Transfer, UUID> {

    Optional<Transfer> findByIdempotencyKey(
            String idempotencyKey
    );

    List<Transfer> findByAccountIdOrderByCreatedAtDesc(
            UUID accountId
    );

    @Query("""
            SELECT COUNT(t)
            FROM Transfer t
            WHERE t.account.id = :accountId
              AND t.createdAt >= :startTime
              AND t.createdAt <= :endTime
            """)
    long countTransactionsWithinWindow(
            @Param("accountId") UUID accountId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );
}