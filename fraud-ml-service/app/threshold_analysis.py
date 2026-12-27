import joblib
import pandas as pd

from sklearn.metrics import (
    precision_score,
    recall_score,
    f1_score,
    confusion_matrix
)

from app.config import (
    PROCESSED_DATA_DIR,
    MODEL_DIR,
    PREPROCESSOR_PATH,
    FEATURE_COLUMNS,
    TARGET_COLUMN
)


def main():

    # Load validation data
    validation = pd.read_csv(
        PROCESSED_DATA_DIR / "validation.csv"
    )

    X_validation = validation[FEATURE_COLUMNS]

    y_validation = validation[TARGET_COLUMN]

    # Load saved artifacts
    preprocessor = joblib.load(
        PREPROCESSOR_PATH
    )

    model = joblib.load(
        MODEL_DIR / "fraud_model.joblib"
    )

    # Transform features
    X_processed = preprocessor.transform(
        X_validation
    )

    # Predict scores
    probabilities = model.predict_proba(
        X_processed
    )[:, 1]

    thresholds = [
        0.20,
        0.30,
        0.40,
        0.50,
        0.60,
        0.70,
        0.82
    ]

    results = []

    for threshold in thresholds:

        predictions = (
            probabilities >= threshold
        ).astype(int)

        tn, fp, fn, tp = confusion_matrix(
            y_validation,
            predictions,
            labels=[0, 1]
        ).ravel()

        results.append({

            "threshold": threshold,

            "precision": precision_score(
                y_validation,
                predictions,
                zero_division=0
            ),

            "recall": recall_score(
                y_validation,
                predictions,
                zero_division=0
            ),

            "f1": f1_score(
                y_validation,
                predictions,
                zero_division=0
            ),

            "false_positives": int(fp),

            "false_negatives": int(fn),

            "true_positives": int(tp)
        })

    results_df = pd.DataFrame(results)

    print("\nTHRESHOLD COMPARISON\n")

    print(
        results_df.to_string(index=False)
    )


if __name__ == "__main__":
    main()