import json
import logging

import joblib

from app.config import (
    MODEL_PATH,
    MODEL_METADATA_PATH,
    FEATURE_COLUMNS
)

logger = logging.getLogger(__name__)


class ModelLoader:

    def __init__(self):

        self.model = None

        self.metadata = None

        self.ready = False

    def load(self):

        if not MODEL_PATH.exists():

            raise FileNotFoundError(
                f"Model not found: {MODEL_PATH}"
            )

        if not MODEL_METADATA_PATH.exists():

            raise FileNotFoundError(
                f"Metadata not found: {MODEL_METADATA_PATH}"
            )

        logger.info(
            "Loading FinGuard AI model"
        )

        self.model = joblib.load(
            MODEL_PATH
        )

        with open(
            MODEL_METADATA_PATH,
            "r",
            encoding="utf-8"
        ) as file:

            self.metadata = json.load(file)

        required_fields = [
            "model_name",
            "model_version",
            "trained_at",
            "features",
            "decision_threshold",
            "selection_metric"
        ]

        for field in required_fields:

            if field not in self.metadata:

                raise ValueError(
                    f"Missing metadata field: {field}"
                )

        if self.metadata["features"] != FEATURE_COLUMNS:

            raise ValueError(
                "Model feature contract mismatch"
            )

        threshold = float(
            self.metadata["decision_threshold"]
        )

        if not 0 < threshold < 1:

            raise ValueError(
                "Invalid decision threshold"
            )

        if not hasattr(
            self.model,
            "predict_proba"
        ):

            raise ValueError(
                "Loaded model does not support predict_proba"
            )

        self.ready = True

        logger.info(
            "Model loaded: %s, version %s",
            self.metadata["model_name"],
            self.metadata["model_version"]
        )


model_loader = ModelLoader()