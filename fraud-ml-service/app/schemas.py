from pydantic import (
    BaseModel,
    Field,
    ConfigDict
)


class FraudPredictionRequest(BaseModel):

    model_config = ConfigDict(
        extra="forbid"
    )

    # Numerical features

    TransactionAmt: float = Field(
        ...,
        gt=0,
        allow_inf_nan=False
    )

    card1: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    card2: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    card3: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    card5: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    addr1: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    addr2: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    C1: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    C2: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    C3: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    C4: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    C5: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    D1: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    D2: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    D3: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    D4: float | None = Field(
        default=None,
        allow_inf_nan=False
    )

    # Categorical features

    ProductCD: str | None = None

    card4: str | None = None

    card6: str | None = None

    P_emaildomain: str | None = None

    R_emaildomain: str | None = None


class FraudPredictionResponse(BaseModel):

    fraud_score: float

    prediction: int

    risk_level: str

    threshold: float

    model_name: str

    model_version: str


class ModelInfoResponse(BaseModel):

    model_name: str

    model_version: str

    trained_at: str

    features: list[str]

    decision_threshold: float

    selection_metric: str