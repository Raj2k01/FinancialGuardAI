package com.finguard.api.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MlPredictionResponse(

        @JsonProperty("fraud_score")
        double fraudScore,

        @JsonProperty("prediction")
        int prediction,

        @JsonProperty("risk_level")
        String riskLevel,

        @JsonProperty("threshold")
        double threshold,

        @JsonProperty("model_name")
        String modelName,

        @JsonProperty("model_version")
        String modelVersion

) {}