package com.finguard.api.service.ml;

import com.finguard.api.domain.Account;
import com.finguard.api.domain.Transfer;
import com.finguard.api.dto.ml.TransactionFeatures;
import com.finguard.api.repository.TransferRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class TransactionFeatureExtractor {

    private final TransferRepository transferRepository;

    public TransactionFeatureExtractor(
            TransferRepository transferRepository
    ) {
        this.transferRepository = transferRepository;
    }

    // ==========================================
    // 1. LOAD TRANSFER INSIDE TRANSACTION
    // ==========================================

    @Transactional(readOnly = true)
    public TransactionFeatures extractByTransferId(
            UUID transferId
    ) {

        Transfer transfer = transferRepository
                .findById(transferId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transfer not found"
                ));

        // The Account association can now be
        // initialized inside this transaction.
        return extract(transfer);
    }

    // ==========================================
    // 2. EXTRACT TRANSACTION FEATURES
    // ==========================================

    public TransactionFeatures extract(
            Transfer transfer
    ) {

        Account account = transfer.getAccount();

        UUID accountId = account.getId();

        UUID transferId = transfer.getId();

        Instant transactionTime = transfer.getCreatedAt();

        BigDecimal amount = transfer.getAmount();

        String currency = transfer.getCurrency();

        String destinationAccount =
                transfer.getDestinationAccount();

        // ==========================================
        // FEATURE 1: ACCOUNT AGE
        // ==========================================

        long accountAgeDays = Math.max(
                0,
                ChronoUnit.DAYS.between(
                        account.getCreatedAt(),
                        transactionTime
                )
        );

        // ==========================================
        // FEATURE 2: TRANSACTIONS LAST 1 HOUR
        // ==========================================

        Instant oneHourAgo = transactionTime.minus(
                Duration.ofHours(1)
        );

        long transactionsLast1h =
                transferRepository.countPreviousTransactions(
                        accountId,
                        oneHourAgo,
                        transactionTime,
                        transferId
                );

        // ==========================================
        // FEATURE 3: AMOUNT LAST 24 HOURS
        // ==========================================

        Instant twentyFourHoursAgo =
                transactionTime.minus(
                        Duration.ofHours(24)
                );

        BigDecimal amountLast24h =
                transferRepository.sumPreviousTransactionAmounts(
                        accountId,
                        twentyFourHoursAgo,
                        transactionTime,
                        transferId
                );

        // ==========================================
        // FEATURE 4: NEW DESTINATION
        // ==========================================

        long previousDestinationCount =
                transferRepository.countPreviousDestinationTransfers(
                        accountId,
                        destinationAccount,
                        transactionTime,
                        transferId
                );

        boolean isNewDestination =
                previousDestinationCount == 0;

        // ==========================================
        // BUILD RESPONSE
        // ==========================================

        return new TransactionFeatures(
                amount.doubleValue(),
                currency,
                accountAgeDays,
                transactionsLast1h,
                amountLast24h.doubleValue(),
                isNewDestination
        );
    }
}