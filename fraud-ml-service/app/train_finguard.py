import json
import logging

from datetime import datetime, timezone
from pathlib import Path

import joblib
import numpy as np
import pandas as pd

from sklearn.pipeline import Pipeline
from sklearn.impute import SimpleImputer
from sklearn.preprocessing import StandardScaler

from sklearn.linear_model import LogisticRegression

from sklearn.metrics import (
    average_precision_score,
    precision_score,
    recall_score,
    f1_score,
    confusion_matrix,
    precision_recall_curve
)

from xgboost import XGBClassifier


# =====================================================
# CONFIGURATION
# =====================================================

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)s | %(message)s"
)

logger = logging.getLogger(__name__)

BASE_DIR = Path(__file__).resolve().parent.parent

DATA_DIR = (
    BASE_DIR / "data" / "processed" / "finguard"
)

MODEL_DIR = BASE_DIR / "models"

MODEL_PATH = (
    MODEL_DIR / "finguard_fraud_model.joblib"
)

METADATA_PATH = (
    MODEL_DIR / "finguard_model_metadata.json"
)

FEATURE_COLUMNS = [
    "amount",
    "transactionsLast1h",
    "amountLast24h",
    "isNewDestination"
]

TARGET_COLUMN = "isFraud"

RANDOM_STATE = 42

MIN_PRECISION = 0.30


# =====================================================
# 1. LOAD DATA
# =====================================================

def load_dataset(filename):

    path = DATA_DIR / filename

    if not path.exists():
        raise FileNotFoundError(
            f"Dataset not found: {path}. "
            "Run Phase 4.8 preprocessing first."
        )

    df = pd.read_csv(path)

    required = (
        ["step"]
        + FEATURE_COLUMNS
        + [TARGET_COLUMN]
    )

    missing = [
        column
        for column in required
        if column not in df.columns
    ]

    if missing:
        raise ValueError(
            f"Missing columns in {filename}: {missing}"
        )

    if df.empty:
        raise ValueError(
            f"{filename} is empty"
        )

    if df[required].isna().any().any():
        raise ValueError(
            f"{filename} contains missing values"
        )

    if not df[TARGET_COLUMN].isin([0, 1]).all():
        raise ValueError(
            f"{filename} contains invalid fraud labels"
        )

    if df[TARGET_COLUMN].nunique() != 2:
        raise ValueError(
            f"{filename} must contain both fraud classes"
        )

    if not np.isfinite(
        df[FEATURE_COLUMNS].to_numpy(dtype=float)
    ).all():
        raise ValueError(
            f"{filename} contains non-finite features"
        )

    logger.info(
        "%s loaded: %s rows",
        filename,
        len(df)
    )

    return df


# =====================================================
# 2. EVALUATION
# =====================================================

def evaluate(y_true, probabilities, threshold):

    predictions = (
        probabilities >= threshold
    ).astype(int)

    tn, fp, fn, tp = confusion_matrix(
        y_true,
        predictions,
        labels=[0, 1]
    ).ravel()

    return {
        "pr_auc": float(
            average_precision_score(
                y_true,
                probabilities
            )
        ),

        "precision": float(
            precision_score(
                y_true,
                predictions,
                zero_division=0
            )
        ),

        "recall": float(
            recall_score(
                y_true,
                predictions,
                zero_division=0
            )
        ),

        "f1": float(
            f1_score(
                y_true,
                predictions,
                zero_division=0
            )
        ),

        "confusion_matrix": {
            "tn": int(tn),
            "fp": int(fp),
            "fn": int(fn),
            "tp": int(tp)
        }
    }


# =====================================================
# 3. THRESHOLD SELECTION
# =====================================================

def select_threshold(y_true, probabilities):

    precision, recall, thresholds = (
        precision_recall_curve(
            y_true,
            probabilities
        )
    )

    precision = precision[:-1]
    recall = recall[:-1]

    f1 = (
        2 * precision * recall
        / np.maximum(
            precision + recall,
            1e-12
        )
    )

    valid_indices = np.flatnonzero(
        precision >= MIN_PRECISION
    )

    if len(valid_indices) == 0:
        raise ValueError(
            "No threshold satisfies minimum precision"
        )

    best_index = valid_indices[
        np.argmax(f1[valid_indices])
    ]

    return float(thresholds[best_index])


# =====================================================
# 4. CREATE MODELS
# =====================================================

def create_models(y_train):

    fraud_count = int(
        (y_train == 1).sum()
    )

    legitimate_count = int(
        (y_train == 0).sum()
    )

    if fraud_count == 0:
        raise ValueError(
            "Training data contains no fraud cases"
        )

    scale_pos_weight = (
        legitimate_count / fraud_count
    )

    logistic_regression = Pipeline([
        (
            "imputer",
            SimpleImputer(strategy="median")
        ),
        (
            "scaler",
            StandardScaler()
        ),
        (
            "classifier",
            LogisticRegression(
                max_iter=1000,
                class_weight="balanced",
                random_state=RANDOM_STATE
            )
        )
    ])

    xgboost = Pipeline([
        (
            "imputer",
            SimpleImputer(strategy="median")
        ),
        (
            "classifier",
            XGBClassifier(
                n_estimators=300,
                max_depth=5,
                learning_rate=0.05,
                subsample=0.8,
                colsample_bytree=0.8,
                scale_pos_weight=scale_pos_weight,
                objective="binary:logistic",
                eval_metric="aucpr",
                tree_method="hist",
                n_jobs=4,
                random_state=RANDOM_STATE
            )
        )
    ])

    return {
        "Logistic Regression": logistic_regression,
        "XGBoost": xgboost
    }


# =====================================================
# 5. MAIN TRAINING
# =====================================================

def main():

    logger.info(
        "Starting FinGuard PaySim model training"
    )

    # ---------------------------------------------
    # Load datasets
    # ---------------------------------------------

    train_df = load_dataset("train.csv")
    validation_df = load_dataset("validation.csv")
    test_df = load_dataset("test.csv")

    # Verify chronological separation

    if not (
        train_df["step"].max()
        < validation_df["step"].min()
        and
        validation_df["step"].max()
        < test_df["step"].min()
    ):
        raise ValueError(
            "Chronological dataset boundaries overlap"
        )

    X_train = train_df[FEATURE_COLUMNS]
    y_train = train_df[TARGET_COLUMN].astype(int)

    X_validation = validation_df[FEATURE_COLUMNS]
    y_validation = validation_df[TARGET_COLUMN].astype(int)

    X_test = test_df[FEATURE_COLUMNS]
    y_test = test_df[TARGET_COLUMN].astype(int)

    # ---------------------------------------------
    # Train candidate models
    # ---------------------------------------------

    models = create_models(y_train)

    best_model = None
    best_name = None
    best_pr_auc = -1.0

    validation_results = {}

    for name, model in models.items():

        logger.info("Training %s", name)

        model.fit(
            X_train,
            y_train
        )

        probabilities = model.predict_proba(
            X_validation
        )[:, 1]

        pr_auc = average_precision_score(
            y_validation,
            probabilities
        )

        validation_results[name] = float(pr_auc)

        logger.info(
            "%s validation PR-AUC: %.4f",
            name,
            pr_auc
        )

        if pr_auc > best_pr_auc:

            best_pr_auc = pr_auc
            best_model = model
            best_name = name

    logger.info(
        "Selected model: %s",
        best_name
    )

    # ---------------------------------------------
    # Select threshold using validation only
    # ---------------------------------------------

    validation_probabilities = (
        best_model.predict_proba(
            X_validation
        )[:, 1]
    )

    threshold = select_threshold(
        y_validation,
        validation_probabilities
    )

    validation_metrics = evaluate(
        y_validation,
        validation_probabilities,
        threshold
    )

    logger.info(
        "Selected threshold: %.6f",
        threshold
    )

    logger.info(
        "Validation metrics: %s",
        validation_metrics
    )

    # ---------------------------------------------
    # Final test evaluation
    # ---------------------------------------------

    test_probabilities = (
        best_model.predict_proba(
            X_test
        )[:, 1]
    )

    test_metrics = evaluate(
        y_test,
        test_probabilities,
        threshold
    )

    logger.info(
        "Final test PR-AUC: %.4f",
        test_metrics["pr_auc"]
    )

    logger.info(
        "Final test precision: %.4f",
        test_metrics["precision"]
    )

    logger.info(
        "Final test recall: %.4f",
        test_metrics["recall"]
    )

    logger.info(
        "Final test F1: %.4f",
        test_metrics["f1"]
    )

    # ---------------------------------------------
    # Save model
    # ---------------------------------------------

    MODEL_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    joblib.dump(
        best_model,
        MODEL_PATH
    )

    metadata = {
        "model_name": best_name,
        "model_version": "0.1.0-paysim",
        "dataset": "PaySim",
        "trained_at": datetime.now(
            timezone.utc
        ).isoformat(),
        "features": FEATURE_COLUMNS,
        "decision_threshold": threshold,
        "minimum_precision": MIN_PRECISION,
        "selection_metric": "validation_pr_auc",
        "validation_pr_auc": best_pr_auc,
        "validation_results": validation_results,
        "validation_metrics": validation_metrics,
        "test_metrics": test_metrics,
        "model_file": MODEL_PATH.name,
        "random_state": RANDOM_STATE
    }

    with open(
        METADATA_PATH,
        "w",
        encoding="utf-8"
    ) as file:

        json.dump(
            metadata,
            file,
            indent=4
        )

    logger.info(
        "Model saved: %s",
        MODEL_PATH
    )

    logger.info(
        "Metadata saved: %s",
        METADATA_PATH
    )

    logger.info(
        "FinGuard PaySim training completed successfully"
    )


if __name__ == "__main__":
    main()