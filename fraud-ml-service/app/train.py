import json
import logging
from datetime import datetime, timezone

import joblib
import numpy as np
import pandas as pd

from sklearn.pipeline import Pipeline

from sklearn.linear_model import LogisticRegression
from sklearn.ensemble import RandomForestClassifier

from sklearn.model_selection import (
    RandomizedSearchCV,
    TimeSeriesSplit
)

from sklearn.metrics import (
    average_precision_score,
    roc_auc_score,
    precision_score,
    recall_score,
    f1_score,
    confusion_matrix,
    precision_recall_curve,
)

from xgboost import XGBClassifier

from app.preprocess import build_preprocessor

from app.config import (
    PROCESSED_DATA_DIR,
    MODEL_DIR,
    MODEL_PATH,
    MODEL_METADATA_PATH,
    PREPROCESSOR_PATH,
    FEATURE_COLUMNS,
    TARGET_COLUMN,
    RANDOM_STATE,
    MODEL_VERSION,
    MIN_PRECISION,
    TUNING_ITERATIONS,
    CV_SPLITS,
    TUNING_JOBS,
)


logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)s | %(message)s"
)

logger = logging.getLogger(__name__)


# =====================================================
# 1. LOAD DATASETS
# =====================================================

def load_data():

    train = pd.read_csv(
        PROCESSED_DATA_DIR / "train.csv"
    )

    validation = pd.read_csv(
        PROCESSED_DATA_DIR / "validation.csv"
    )

    test = pd.read_csv(
        PROCESSED_DATA_DIR / "test.csv"
    )

    logger.info(
        "Train rows: %s",
        len(train)
    )

    logger.info(
        "Validation rows: %s",
        len(validation)
    )

    logger.info(
        "Test rows: %s",
        len(test)
    )

    return train, validation, test


# =====================================================
# 2. SPLIT FEATURES AND TARGET
# =====================================================

def split_features_target(df):

    X = df[FEATURE_COLUMNS]

    y = df[TARGET_COLUMN].astype(int)

    if y.nunique() != 2:

        raise ValueError(
            "Dataset must contain both fraud classes"
        )

    return X, y


# =====================================================
# 3. EVALUATE MODEL
# =====================================================

def evaluate_model(
        y_true,
        probabilities,
        threshold=0.5
):

    probabilities = np.asarray(
        probabilities,
        dtype=float
    )

    if not np.isfinite(probabilities).all():
        raise ValueError(
            "Model returned invalid scores"
        )

    predictions = (
        probabilities >= threshold
    ).astype(int)

    tn, fp, fn, tp = confusion_matrix(
        y_true,
        predictions,
        labels=[0, 1]
    ).ravel()

    false_positive_rate = (
        fp / (fp + tn)
        if (fp + tn) > 0
        else 0.0
    )

    return {

        "pr_auc": float(
            average_precision_score(
                y_true,
                probabilities
            )
        ),

        "roc_auc": float(
            roc_auc_score(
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

        "false_positive_rate": float(
            false_positive_rate
        ),

        "confusion_matrix": {
            "tn": int(tn),
            "fp": int(fp),
            "fn": int(fn),
            "tp": int(tp)
        }
    }


# =====================================================
# 4. THRESHOLD OPTIMIZATION
# =====================================================

def select_threshold(
        y_true,
        probabilities,
        min_precision=MIN_PRECISION
):

    precision, recall, thresholds = (
        precision_recall_curve(
            y_true,
            probabilities
        )
    )

    precision = precision[:-1]

    recall = recall[:-1]

    f1_scores = (
        2 * precision * recall
        / np.maximum(
            precision + recall,
            1e-12
        )
    )

    valid_mask = (
        precision >= min_precision
    )

    if not valid_mask.any():

        raise ValueError(
            "No threshold satisfies minimum precision"
        )

    valid_indices = np.flatnonzero(
        valid_mask
    )

    best_index = valid_indices[
        np.argmax(
            f1_scores[valid_mask]
        )
    ]

    return float(
        thresholds[best_index]
    )


# =====================================================
# 5. CREATE BASELINE PIPELINES
# =====================================================

def create_baseline_models(y_train):

    fraud_count = int(
        (y_train == 1).sum()
    )

    legitimate_count = int(
        (y_train == 0).sum()
    )

    scale_pos_weight = (
        legitimate_count / fraud_count
    )

    models = {

        "Logistic Regression": Pipeline([
            (
                "preprocessor",
                build_preprocessor()
            ),
            (
                "classifier",
                LogisticRegression(
                    max_iter=1000,
                    class_weight="balanced",
                    random_state=RANDOM_STATE
                )
            )
        ]),

        "Random Forest": Pipeline([
            (
                "preprocessor",
                build_preprocessor()
            ),
            (
                "classifier",
                RandomForestClassifier(
                    n_estimators=150,
                    max_depth=12,
                    min_samples_leaf=5,
                    class_weight="balanced_subsample",
                    n_jobs=-1,
                    random_state=RANDOM_STATE
                )
            )
        ]),

        "XGBoost Baseline": Pipeline([
            (
                "preprocessor",
                build_preprocessor()
            ),
            (
                "classifier",
                XGBClassifier(
                    n_estimators=250,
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
    }

    return models, scale_pos_weight


# =====================================================
# 6. TUNE XGBOOST PIPELINE
# =====================================================

def tune_xgboost(
        X_train,
        y_train,
        scale_pos_weight
):

    logger.info(
        "Starting leakage-safe XGBoost tuning"
    )

    pipeline = Pipeline([
        (
            "preprocessor",
            build_preprocessor()
        ),
        (
            "classifier",
            XGBClassifier(
                objective="binary:logistic",
                eval_metric="aucpr",
                tree_method="hist",
                scale_pos_weight=scale_pos_weight,
                n_jobs=2,
                random_state=RANDOM_STATE
            )
        )
    ])

    parameter_distributions = {

        "classifier__n_estimators": [
            200,
            400,
            600
        ],

        "classifier__max_depth": [
            3,
            5,
            7
        ],

        "classifier__learning_rate": [
            0.03,
            0.05,
            0.1
        ],

        "classifier__subsample": [
            0.7,
            0.85,
            1.0
        ],

        "classifier__colsample_bytree": [
            0.7,
            0.85,
            1.0
        ],

        "classifier__min_child_weight": [
            1,
            3,
            5
        ],

        "classifier__reg_lambda": [
            1,
            5,
            10
        ]
    }

    time_series_cv = TimeSeriesSplit(
        n_splits=CV_SPLITS
    )

    search = RandomizedSearchCV(
        estimator=pipeline,
        param_distributions=parameter_distributions,
        n_iter=TUNING_ITERATIONS,
        scoring="average_precision",
        cv=time_series_cv,
        n_jobs=TUNING_JOBS,
        random_state=RANDOM_STATE,
        verbose=1,
        refit=True,
        error_score="raise"
    )

    search.fit(
        X_train,
        y_train
    )

    logger.info(
        "Best CV PR-AUC: %.4f",
        search.best_score_
    )

    logger.info(
        "Best parameters: %s",
        search.best_params_
    )

    return (
        search.best_estimator_,
        search.best_params_,
        float(search.best_score_)
    )


# =====================================================
# 7. MAIN TRAINING PIPELINE
# =====================================================

def main():

    logger.info(
        "Starting leakage-safe FinGuard AI training"
    )

    # -------------------------------------------------
    # STEP 1: LOAD DATA
    # -------------------------------------------------

    train_df, validation_df, test_df = (
        load_data()
    )

    X_train, y_train = split_features_target(
        train_df
    )

    X_validation, y_validation = split_features_target(
        validation_df
    )

    X_test, y_test = split_features_target(
        test_df
    )

    # -------------------------------------------------
    # STEP 2: TRAIN BASELINE MODELS
    # -------------------------------------------------

    baseline_models, scale_pos_weight = (
        create_baseline_models(y_train)
    )

    validation_results = {}

    best_model = None

    best_model_name = None

    best_pr_auc = -1.0

    for name, model in baseline_models.items():

        logger.info(
            "Training %s",
            name
        )

        model.fit(
            X_train,
            y_train
        )

        probabilities = model.predict_proba(
            X_validation
        )[:, 1]

        metrics = evaluate_model(
            y_validation,
            probabilities
        )

        validation_results[name] = metrics

        logger.info(
            "%s validation PR-AUC: %.4f",
            name,
            metrics["pr_auc"]
        )

        if metrics["pr_auc"] > best_pr_auc:

            best_pr_auc = metrics["pr_auc"]

            best_model = model

            best_model_name = name

    # -------------------------------------------------
    # STEP 3: TUNE XGBOOST
    # -------------------------------------------------

    tuned_model, best_params, best_cv_score = (
        tune_xgboost(
            X_train,
            y_train,
            scale_pos_weight
        )
    )

    tuned_probabilities = (
        tuned_model.predict_proba(
            X_validation
        )[:, 1]
    )

    tuned_metrics = evaluate_model(
        y_validation,
        tuned_probabilities
    )

    validation_results[
        "XGBoost Tuned"
    ] = tuned_metrics

    logger.info(
        "Tuned XGBoost validation PR-AUC: %.4f",
        tuned_metrics["pr_auc"]
    )

    if tuned_metrics["pr_auc"] > best_pr_auc:

        best_model = tuned_model

        best_model_name = "XGBoost Tuned"

        best_pr_auc = tuned_metrics["pr_auc"]

    logger.info(
        "Selected model: %s",
        best_model_name
    )

    # -------------------------------------------------
    # STEP 4: OPTIMIZE THRESHOLD
    # -------------------------------------------------

    validation_probabilities = (
        best_model.predict_proba(
            X_validation
        )[:, 1]
    )

    best_threshold = select_threshold(
        y_validation,
        validation_probabilities
    )

    validation_threshold_metrics = evaluate_model(
        y_validation,
        validation_probabilities,
        best_threshold
    )

    logger.info(
        "Selected threshold: %.6f",
        best_threshold
    )

    logger.info(
        "Validation precision: %.4f",
        validation_threshold_metrics["precision"]
    )

    logger.info(
        "Validation recall: %.4f",
        validation_threshold_metrics["recall"]
    )

    logger.info(
        "Validation F1: %.4f",
        validation_threshold_metrics["f1"]
    )

    # -------------------------------------------------
    # STEP 5: FINAL TEST EVALUATION
    # -------------------------------------------------

    test_probabilities = (
        best_model.predict_proba(
            X_test
        )[:, 1]
    )

    test_metrics = evaluate_model(
        y_test,
        test_probabilities,
        best_threshold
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

    # -------------------------------------------------
    # STEP 6: SAVE MODEL PIPELINE
    # -------------------------------------------------

    MODEL_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    joblib.dump(
        best_model,
        MODEL_PATH
    )

    logger.info(
        "Model pipeline saved: %s",
        MODEL_PATH
    )

    # -------------------------------------------------
    # STEP 7: SAVE METADATA
    # -------------------------------------------------

    metadata = {

        "model_name": best_model_name,

        "model_version": MODEL_VERSION,

        "trained_at": datetime.now(
            timezone.utc
        ).isoformat(),

        "features": FEATURE_COLUMNS,

        "decision_threshold": best_threshold,

        "minimum_precision": MIN_PRECISION,

        "selection_metric": "validation_pr_auc",

        "validation_results": validation_results,

        "selected_validation_metrics": (
            validation_threshold_metrics
        ),

        "test_metrics": test_metrics,

        "tuning": {

            "method": "RandomizedSearchCV",

            "iterations": TUNING_ITERATIONS,

            "cv_splits": CV_SPLITS,

            "best_cv_pr_auc": best_cv_score,

            "best_parameters": best_params

        },

        "model_file": "fraud_model.joblib",

        "artifact_type": "sklearn_pipeline",

        "preprocessing_included": True,

        "random_state": RANDOM_STATE

    }

    with open(
        MODEL_METADATA_PATH,
        "w",
        encoding="utf-8"
    ) as file:

        json.dump(
            metadata,
            file,
            indent=4
        )

    logger.info(
        "Metadata saved: %s",
        MODEL_METADATA_PATH
    )

    logger.info(
        "Leakage-safe training completed successfully"
    )


if __name__ == "__main__":
    main()