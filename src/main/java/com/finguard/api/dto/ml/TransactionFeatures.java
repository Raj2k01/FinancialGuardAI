package com.finguard.api.dto.ml;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record TransactionFeatures(

        @NotNull
        @DecimalMin(value = "0.0", inclusive = false)
        Double amount,

        @NotBlank
        String currency,

        @NotNull
        @PositiveOrZero
        Long accountAgeDays,

        @NotNull
        @PositiveOrZero
        Long transactionsLast1h,

        @NotNull
        @PositiveOrZero
        Double amountLast24h,

        @NotNull
        Boolean isNewDestination

) {}