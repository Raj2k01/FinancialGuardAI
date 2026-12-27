import logging

from contextlib import asynccontextmanager

from fastapi import (
    FastAPI,
    HTTPException
)

from app.model_loader import model_loader

from app.predict import predict_fraud

from app.schemas import (
    FraudPredictionRequest,
    FraudPredictionResponse,
    ModelInfoResponse
)


logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)s | %(message)s"
)

logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(app: FastAPI):

    logger.info(
        "Starting FinGuard AI ML Service"
    )

    model_loader.load()

    yield

    logger.info(
        "Stopping FinGuard AI ML Service"
    )


app = FastAPI(
    title="FinGuard AI ML Service",
    description="Fraud Detection ML Prediction API",
    version="1.1.0",
    lifespan=lifespan
)


@app.get("/health")
def health():

    return {
        "status": (
            "UP"
            if model_loader.ready
            else "DOWN"
        ),
        "model_loaded": model_loader.ready
    }


@app.get(
    "/model/info",
    response_model=ModelInfoResponse
)
def model_info():

    if not model_loader.ready:

        raise HTTPException(
            status_code=503,
            detail="Model unavailable"
        )

    metadata = model_loader.metadata

    return ModelInfoResponse(
        model_name=metadata["model_name"],
        model_version=metadata["model_version"],
        trained_at=metadata["trained_at"],
        features=metadata["features"],
        decision_threshold=metadata["decision_threshold"],
        selection_metric=metadata["selection_metric"]
    )


@app.post(
    "/predict",
    response_model=FraudPredictionResponse
)
def predict(
        request: FraudPredictionRequest
):

    if not model_loader.ready:

        raise HTTPException(
            status_code=503,
            detail="Model unavailable"
        )

    try:

        return predict_fraud(
            request
        )

    except Exception as exception:

        logger.exception(
            "Prediction failed"
        )

        raise HTTPException(
            status_code=500,
            detail="Prediction failed"
        ) from exception