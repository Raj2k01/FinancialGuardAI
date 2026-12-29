package com.finguard.api.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record MlPredictionRequest(

        @NotNull
        @DecimalMin(value = "0.0", inclusive = false)
        @JsonProperty("TransactionAmt")
        Double transactionAmt,

        @JsonProperty("card1")
        Double card1,

        @JsonProperty("card2")
        Double card2,

        @JsonProperty("card3")
        Double card3,

        @JsonProperty("card5")
        Double card5,

        @JsonProperty("addr1")
        Double addr1,

        @JsonProperty("addr2")
        Double addr2,

        @JsonProperty("C1")
        Double c1,

        @JsonProperty("C2")
        Double c2,

        @JsonProperty("C3")
        Double c3,

        @JsonProperty("C4")
        Double c4,

        @JsonProperty("C5")
        Double c5,

        @JsonProperty("D1")
        Double d1,

        @JsonProperty("D2")
        Double d2,

        @JsonProperty("D3")
        Double d3,

        @JsonProperty("D4")
        Double d4,

        @JsonProperty("ProductCD")
        String productCD,

        @JsonProperty("card4")
        String card4,

        @JsonProperty("card6")
        String card6,

        @JsonProperty("P_emaildomain")
        String pEmaildomain,

        @JsonProperty("R_emaildomain")
        String rEmaildomain

) {}
