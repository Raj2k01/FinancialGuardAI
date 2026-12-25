package com.finguard.api;

import com.finguard.api.domain.Account;
import com.finguard.api.domain.Transfer;
import com.finguard.api.repository.*;
import com.finguard.api.service.BankingService;
import com.finguard.api.web.ApiDtos.*;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BankingServiceTest {

    @Test
    void createsPendingTransfer() {

        var accounts = mock(AccountRepository.class);
        var transfers = mock(TransferRepository.class);

        Account account = new Account(
                "ACC100",
                "Demo User",
                "INR"
        );

        when(accounts.findById(account.getId()))
                .thenReturn(Optional.of(account));

        when(transfers.findByIdempotencyKey("key-1"))
                .thenReturn(Optional.empty());

        when(transfers.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BankingService service = new BankingService(accounts, transfers);

        TransferView result = service.createTransfer(
                "key-1",
                new CreateTransfer(
                        account.getId(),
                        new BigDecimal("100.00"),
                        "ACC200"
                )
        );

        assertEquals("PENDING", result.status().name());
        assertEquals(new BigDecimal("100.00"), result.amount());
        assertEquals(account.getId(), result.accountId());
    }

    @Test
    void replaysSameIdempotencyKey() {

        var accounts = mock(AccountRepository.class);
        var transfers = mock(TransferRepository.class);

        Account account = new Account(
                "ACC100",
                "Demo User",
                "INR"
        );

        Transfer previous = new Transfer(
                account,
                "same",
                new BigDecimal("50.00"),
                "ACC200"
        );

        when(transfers.findByIdempotencyKey("same"))
                .thenReturn(Optional.of(previous));

        BankingService service = new BankingService(accounts, transfers);

        TransferView result = service.createTransfer(
                "same",
                new CreateTransfer(
                        account.getId(),
                        new BigDecimal("50.00"),
                        "ACC200"
                )
        );

        assertEquals(previous.getId(), result.id());
        verify(transfers, never()).save(any());
    }
}