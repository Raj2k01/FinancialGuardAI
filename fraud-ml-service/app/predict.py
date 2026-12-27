import logging
import math

import numpy as np
import pandas as pd

from app.config import (
    FEATURE_COLUMNS,
    NUMERICAL_FEATURES,
    CATEGORICAL_FEATURES
)

from app.model_loader import model_loader

from app.schemas import (
    FraudPredictionRequest,
    FraudPredictionResponse
)


logger = logging.getLogger(__name__)


# =====================================================
# 1. DETERMINE RISK LEVEL
# =====================================================

def determine_risk_level(
        score: float
) -> str:

    if score >= 0.75:
        return "HIGH"

    elif score >= 0.40:
        return "MEDIUM"

    return "LOW"


# =====================================================
# 2. PREPARE PREDICTION INPUT
# =====================================================

def prepare_prediction_input(
        request: FraudPredictionRequest
) -> pd.DataFrame:

    request_data = request.model_dump()

    # -----------------------------------------
    # Handle numerical features
    # -----------------------------------------

    for column in NUMERICAL_FEATURES:

        value = request_data.get(column)

        if value is None:

            request_data[column] = np.nan

        else:

            numeric_value = float(value)

            if not math.isfinite(numeric_value):

                raise ValueError(
                    f"Invalid numerical value: {column}"
                )

            request_data[column] = numeric_value

    # -----------------------------------------
    # Handle categorical features
    # -----------------------------------------

    for column in CATEGORICAL_FEATURES:

        value = request_data.get(column)

        if value is None:

            request_data[column] = "MISSING"

        else:

            request_data[column] = str(value)

    # -----------------------------------------
    # Create DataFrame
    # -----------------------------------------

    input_dataframe = pd.DataFrame(
        [request_data]
    )

    # Preserve training feature order
    input_dataframe = input_dataframe[
        FEATURE_COLUMNS
    ]

    return input_dataframe


# =====================================================
# 3. VALIDATE MODEL SCORE
# =====================================================

def validate_score(score: float):

    if not math.isfinite(score):

        raise ValueError(
            "Model returned a non-finite fraud score"
        )

    if not 0 <= score <= 1:

        raise ValueError(
            "Fraud score must be between 0 and 1"
        )


# =====================================================
# 4. PREDICT FRAUD
# =====================================================

def predict_fraud(
        request: FraudPredictionRequest
) -> FraudPredictionResponse:

    # -----------------------------------------
    # Check model availability
    # -----------------------------------------

    if not model_loader.ready:

        raise RuntimeError(
            "Fraud detection model is not loaded"
        )

    # -----------------------------------------
    # Prepare input features
    # -----------------------------------------

    input_dataframe = (
        prepare_prediction_input(request)
    )

    # -----------------------------------------
    # Generate prediction
    # -----------------------------------------

    # IMPORTANT:
    # The saved model already contains
    # the preprocessing pipeline.
    #
    # Do NOT call preprocessor.transform().

    probabilities = (
        model_loader.model.predict_proba(
            input_dataframe
        )
    )

    fraud_score = float(
        probabilities[0][1]
    )

    validate_score(
        fraud_score
    )

    # -----------------------------------------
    # Read model metadata
    # -----------------------------------------

    metadata = model_loader.metadata

    threshold = float(
        metadata["decision_threshold"]
    )

    model_name = metadata["model_name"]

    model_version = metadata["model_version"]

    # -----------------------------------------
    # Determine prediction
    # -----------------------------------------

    prediction = int(
        fraud_score >= threshold
    )

    # -----------------------------------------
    # Determine risk level
    # -----------------------------------------

    risk_level = determine_risk_level(
        fraud_score
    )

    # -----------------------------------------
    # Log prediction
    # -----------------------------------------

    logger.info(
        "Fraud prediction completed | "
        "score=%.6f | "
        "threshold=%.6f | "
        "prediction=%s | "
        "risk_level=%s",
        fraud_score,
        threshold,
        prediction,
        risk_level
    )

    # -----------------------------------------
    # Return response
    # -----------------------------------------

    return FraudPredictionResponse(

        fraud_score=round(
            fraud_score,
            6
        ),

        prediction=prediction,

        risk_level=risk_level,

        threshold=threshold,

        model_name=model_name,

        model_version=model_version

    )