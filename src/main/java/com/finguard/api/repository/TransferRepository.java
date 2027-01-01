package com.finguard.api.repository;

import com.finguard.api.domain.Transfer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository
        extends JpaRepository<Transfer, UUID> {

    // ==========================================
    // EXISTING METHODS
    // ==========================================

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

    // ==========================================
    // NEW ML FEATURE QUERIES
    // ==========================================

    // 1. Count previous transactions in 1 hour

    @Query("""
            SELECT COUNT(t)
            FROM Transfer t
            WHERE t.account.id = :accountId
              AND t.createdAt >= :startTime
              AND t.createdAt < :endTime
              AND t.id <> :currentTransferId
            """)
    long countPreviousTransactions(
            @Param("accountId") UUID accountId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("currentTransferId") UUID currentTransferId
    );

    // 2. Sum previous transaction amounts in 24 hours

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transfer t
            WHERE t.account.id = :accountId
              AND t.createdAt >= :startTime
              AND t.createdAt < :endTime
              AND t.id <> :currentTransferId
            """)
    BigDecimal sumPreviousTransactionAmounts(
            @Param("accountId") UUID accountId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("currentTransferId") UUID currentTransferId
    );

    // 3. Check whether destination was previously used

    @Query("""
            SELECT COUNT(t)
            FROM Transfer t
            WHERE t.account.id = :accountId
              AND t.destinationAccount = :destinationAccount
              AND t.createdAt < :currentTime
              AND t.id <> :currentTransferId
            """)
    long countPreviousDestinationTransfers(
            @Param("accountId") UUID accountId,
            @Param("destinationAccount") String destinationAccount,
            @Param("currentTime") Instant currentTime,
            @Param("currentTransferId") UUID currentTransferId
    );
}
