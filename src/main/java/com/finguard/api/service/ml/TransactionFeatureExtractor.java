package com.finguard.api.service.ml;

import com.finguard.api.domain.Account;
import com.finguard.api.domain.Transfer;
import com.finguard.api.dto.ml.TransactionFeatures;
import com.finguard.api.repository.TransferRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional(readOnly = true)
    public TransactionFeatures extract(
            Transfer transfer
    ) {

        // ==========================================
        // 1. BASIC TRANSACTION DATA
        // ==========================================

        Account account = transfer.getAccount();

        UUID accountId = account.getId();

        UUID transferId = transfer.getId();

        Instant transactionTime = transfer.getCreatedAt();

        BigDecimal amount = transfer.getAmount();

        String currency = transfer.getCurrency();

        String destinationAccount =
                transfer.getDestinationAccount();

        // ==========================================
        // 2. ACCOUNT AGE
        // ==========================================

        long accountAgeDays = Math.max(
                0,
                ChronoUnit.DAYS.between(
                        account.getCreatedAt(),
                        transactionTime
                )
        );

        // ==========================================
        // 3. TRANSACTIONS IN LAST 1 HOUR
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
        // 4. AMOUNT IN LAST 24 HOURS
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
        // 5. NEW DESTINATION CHECK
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
        // 6. BUILD FEATURE DTO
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