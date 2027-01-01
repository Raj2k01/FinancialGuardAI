package com.finguard.api.ml;

import com.finguard.api.domain.Account;
import com.finguard.api.domain.Transfer;
import com.finguard.api.dto.ml.TransactionFeatures;
import com.finguard.api.repository.TransferRepository;

import com.finguard.api.service.ml.TransactionFeatureExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionFeatureExtractorTest {

    @Mock
    private TransferRepository transferRepository;

    @InjectMocks
    private TransactionFeatureExtractor extractor;

    private Account account;
    private Transfer transfer;

    @BeforeEach
    void setUp() {

        account = new Account(
                "ACC-1001",
                "Test User",
                "INR"
        );

        transfer = new Transfer(
                account,
                UUID.randomUUID().toString(),
                new BigDecimal("15000.00"),
                "ACC-9001"
        );

        // Set transaction time three days after
        // account creation for predictable testing.
        transfer.setCreatedAt(
                account.getCreatedAt().plusSeconds(3 * 86400L)
        );
    }

    @Test
    void shouldExtractTransactionFeatures() {

        when(transferRepository.countPreviousTransactions(
                any(UUID.class),
                any(Instant.class),
                any(Instant.class),
                any(UUID.class)
        )).thenReturn(3L);

        when(transferRepository.sumPreviousTransactionAmounts(
                any(UUID.class),
                any(Instant.class),
                any(Instant.class),
                any(UUID.class)
        )).thenReturn(new BigDecimal("45000.00"));

        when(transferRepository.countPreviousDestinationTransfers(
                any(UUID.class),
                anyString(),
                any(Instant.class),
                any(UUID.class)
        )).thenReturn(0L);

        TransactionFeatures features =
                extractor.extract(transfer);

        assertEquals(15000.0, features.amount());
        assertEquals("INR", features.currency());
        assertEquals(3L, features.accountAgeDays());
        assertEquals(3L, features.transactionsLast1h());
        assertEquals(45000.0, features.amountLast24h());
        assertTrue(features.isNewDestination());
    }

    @Test
    void shouldIdentifyExistingDestination() {

        when(transferRepository.countPreviousTransactions(
                any(UUID.class),
                any(Instant.class),
                any(Instant.class),
                any(UUID.class)
        )).thenReturn(0L);

        when(transferRepository.sumPreviousTransactionAmounts(
                any(UUID.class),
                any(Instant.class),
                any(Instant.class),
                any(UUID.class)
        )).thenReturn(BigDecimal.ZERO);

        when(transferRepository.countPreviousDestinationTransfers(
                any(UUID.class),
                anyString(),
                any(Instant.class),
                any(UUID.class)
        )).thenReturn(2L);

        TransactionFeatures features =
                extractor.extract(transfer);

        assertFalse(features.isNewDestination());
        assertEquals(0L, features.transactionsLast1h());
        assertEquals(0.0, features.amountLast24h());
    }
}