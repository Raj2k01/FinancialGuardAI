package com.finguard.api.web;

import com.finguard.api.domain.*;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ApiDtos {

    private ApiDtos() {
    }

    // ACCOUNT REQUEST
    public record CreateAccount(

            @NotBlank
            @Size(max = 32)
            String accountNumber,

            @NotBlank
            @Size(max = 120)
            String ownerName,

            @NotBlank
            @Pattern(regexp = "[A-Z]{3}")
            String currency

    ) {
    }

    // ACCOUNT RESPONSE
    public record AccountView(

            UUID id,
            String accountNumber,
            String ownerName,
            String currency,
            AccountStatus status,
            Instant createdAt

    ) {

        public static AccountView from(Account account) {

            return new AccountView(
                    account.getId(),
                    account.getAccountNumber(),
                    account.getOwnerName(),
                    account.getCurrency(),
                    account.getStatus(),
                    account.getCreatedAt()
            );
        }
    }

    // TRANSACTION REQUEST
    public record CreateTransfer(

            @NotNull
            UUID accountId,

            @NotNull
            @DecimalMin("0.01")
            @Digits(integer = 17, fraction = 2)
            BigDecimal amount,

            @NotBlank
            @Size(max = 32)
            String destinationAccount

    ) {
    }

    // TRANSACTION RESPONSE
    public record TransferView(

            UUID id,
            UUID accountId,
            BigDecimal amount,
            String currency,
            String destinationAccount,
            TransactionStatus status,
            Instant createdAt

    ) {

        public static TransferView from(Transfer transfer) {

            return new TransferView(
                    transfer.id,

                    // FIX: Access account ID through getter
                    transfer.account.getId(),

                    transfer.amount,
                    transfer.currency,
                    transfer.destinationAccount,
                    transfer.status,
                    transfer.createdAt
            );
        }
    }
}