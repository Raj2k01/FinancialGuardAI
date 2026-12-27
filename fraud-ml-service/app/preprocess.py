import json
import logging

import joblib
import numpy as np
import pandas as pd

from sklearn.compose import ColumnTransformer
from sklearn.impute import SimpleImputer
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import (
    OneHotEncoder,
    StandardScaler
)

from app.config import (
    TRANSACTION_DATA_PATH,
    PROCESSED_DATA_DIR,
    MODEL_DIR,
    PREPROCESSOR_PATH,
    TARGET_COLUMN,
    TRANSACTION_ID_COLUMN,
    TIME_COLUMN,
    NUMERICAL_FEATURES,
    CATEGORICAL_FEATURES,
    FEATURE_COLUMNS,
    TRAIN_RATIO,
    VALIDATION_RATIO,
    TEST_RATIO,
)


logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)s | %(message)s"
)

logger = logging.getLogger(__name__)


# =====================================================
# 1. LOAD DATASET
# =====================================================

def load_dataset():

    logger.info("Loading transaction dataset")

    if not TRANSACTION_DATA_PATH.exists():

        raise FileNotFoundError(
            f"Dataset not found: {TRANSACTION_DATA_PATH}"
        )

    df = pd.read_csv(
        TRANSACTION_DATA_PATH
    )

    logger.info(
        "Dataset loaded: %s rows, %s columns",
        len(df),
        len(df.columns)
    )

    return df


# =====================================================
# 2. VALIDATE DATASET
# =====================================================

def validate_dataset(df):

    required_columns = [

        TRANSACTION_ID_COLUMN,

        TIME_COLUMN,

        TARGET_COLUMN,

        *FEATURE_COLUMNS

    ]

    missing_columns = [

        column
        for column in required_columns
        if column not in df.columns

    ]

    if missing_columns:

        raise ValueError(
            f"Missing columns: {missing_columns}"
        )

    if df.empty:

        raise ValueError(
            "Dataset is empty"
        )

    if df[TRANSACTION_ID_COLUMN].duplicated().any():

        raise ValueError(
            "Duplicate transaction IDs detected"
        )

    if df[TARGET_COLUMN].isna().any():

        raise ValueError(
            "Missing fraud labels detected"
        )

    if not df[TARGET_COLUMN].isin([0, 1]).all():

        raise ValueError(
            "Fraud labels must be 0 or 1"
        )

    if df[TIME_COLUMN].isna().any():

        raise ValueError(
            "Missing transaction timestamps"
        )

    if not np.isfinite(
        df[TIME_COLUMN].to_numpy(dtype=float)
    ).all():

        raise ValueError(
            "Invalid transaction timestamps"
        )

    logger.info(
        "Dataset validation successful"
    )


# =====================================================
# 3. PREPARE FEATURES
# =====================================================

def prepare_features(df):

    logger.info(
        "Preparing numerical and categorical features"
    )

    data = df.copy()

    # Numerical features
    for column in NUMERICAL_FEATURES:

        data[column] = pd.to_numeric(
            data[column],
            errors="coerce"
        )

        data[column] = data[column].replace(
            [np.inf, -np.inf],
            np.nan
        )

    # Categorical features
    for column in CATEGORICAL_FEATURES:

        data[column] = (
            data[column]
            .astype("string")
            .fillna("MISSING")
            .astype(str)
        )

    return data


# =====================================================
# 4. CHRONOLOGICAL SPLIT
# =====================================================

def chronological_split(df):

    logger.info(
        "Performing chronological split"
    )

    data = df.sort_values(
        by=[
            TIME_COLUMN,
            TRANSACTION_ID_COLUMN
        ]
    ).reset_index(drop=True)

    total_rows = len(data)

    train_end = int(
        total_rows * TRAIN_RATIO
    )

    validation_end = int(
        total_rows * (
            TRAIN_RATIO + VALIDATION_RATIO
        )
    )

    # Keep identical timestamps together.
    # Move each boundary forward to the next
    # distinct timestamp.

    times = data[TIME_COLUMN].to_numpy()

    while (
        train_end < total_rows
        and times[train_end] == times[train_end - 1]
    ):
        train_end += 1

    while (
        validation_end < total_rows
        and times[validation_end] == times[validation_end - 1]
    ):
        validation_end += 1

    if not (
        0 < train_end < validation_end < total_rows
    ):
        raise ValueError(
            "Unable to create nonempty chronological splits"
        )

    train_df = data.iloc[
        :train_end
    ].copy()

    validation_df = data.iloc[
        train_end:validation_end
    ].copy()

    test_df = data.iloc[
        validation_end:
    ].copy()

    logger.info(
        "Train rows: %s",
        len(train_df)
    )

    logger.info(
        "Validation rows: %s",
        len(validation_df)
    )

    logger.info(
        "Test rows: %s",
        len(test_df)
    )

    return (
        train_df,
        validation_df,
        test_df
    )


# =====================================================
# 5. BUILD PREPROCESSOR
# =====================================================

def build_preprocessor():

    logger.info(
        "Building preprocessing pipeline"
    )

    numerical_pipeline = Pipeline(
        steps=[

            (
                "imputer",
                SimpleImputer(
                    strategy="median"
                )
            ),

            (
                "scaler",
                StandardScaler()
            )

        ]
    )

    categorical_pipeline = Pipeline(
        steps=[

            (
                "imputer",
                SimpleImputer(
                    strategy="constant",
                    fill_value="MISSING"
                )
            ),

            (
                "encoder",
                OneHotEncoder(
                    handle_unknown="ignore",
                    sparse_output=True
                )
            )

        ]
    )

    preprocessor = ColumnTransformer(
        transformers=[

            (
                "numerical",
                numerical_pipeline,
                NUMERICAL_FEATURES
            ),

            (
                "categorical",
                categorical_pipeline,
                CATEGORICAL_FEATURES
            )

        ],
        sparse_threshold=1.0
    )

    return preprocessor


# =====================================================
# 6. SAVE DATASET
# =====================================================

def save_dataset(df, filename):

    PROCESSED_DATA_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    output_path = (
        PROCESSED_DATA_DIR / filename
    )

    df.to_csv(
        output_path,
        index=False
    )

    logger.info(
        "Saved dataset: %s",
        output_path
    )


# =====================================================
# 7. FRAUD STATISTICS
# =====================================================

def calculate_fraud_statistics(
        df,
        dataset_name
):

    total = len(df)

    fraud = int(
        df[TARGET_COLUMN].sum()
    )

    fraud_percentage = (
        fraud / total
    ) * 100

    logger.info(
        "%s: rows=%s, fraud=%s, fraud_rate=%.4f%%",
        dataset_name,
        total,
        fraud,
        fraud_percentage
    )

    return {

        "rows": total,

        "fraud_count": fraud,

        "fraud_percentage": fraud_percentage

    }


# =====================================================
# 8. MAIN PREPROCESSING PIPELINE
# =====================================================

def main():

    logger.info(
        "Starting FinGuard AI preprocessing"
    )

    # Load
    df = load_dataset()

    # Validate
    validate_dataset(df)

    # Prepare
    df = prepare_features(df)

    # Split
    train_df, validation_df, test_df = (
        chronological_split(df)
    )

    # Verify fraud classes
    for name, split_df in [

        ("train", train_df),

        ("validation", validation_df),

        ("test", test_df)

    ]:

        if split_df[TARGET_COLUMN].nunique() != 2:

            raise ValueError(
                f"{name} split must contain both classes"
            )

    # Training features
    X_train = train_df[
        FEATURE_COLUMNS
    ]

    # Validation features
    X_validation = validation_df[
        FEATURE_COLUMNS
    ]

    # Test features
    X_test = test_df[
        FEATURE_COLUMNS
    ]

    # Build preprocessing pipeline
    preprocessor = build_preprocessor()

    # Fit ONLY on training data
    preprocessor.fit(
        X_train
    )

    # Transform all splits
    X_train_processed = (
        preprocessor.transform(X_train)
    )

    X_validation_processed = (
        preprocessor.transform(X_validation)
    )

    X_test_processed = (
        preprocessor.transform(X_test)
    )

    # Save preprocessor
    MODEL_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    joblib.dump(
        preprocessor,
        PREPROCESSOR_PATH
    )

    logger.info(
        "Preprocessor saved: %s",
        PREPROCESSOR_PATH
    )

    # Save selected raw features and labels.
    # train.py will apply the saved preprocessor.

    selected_columns = (
        FEATURE_COLUMNS + [TARGET_COLUMN]
    )

    save_dataset(
        train_df[selected_columns],
        "train.csv"
    )

    save_dataset(
        validation_df[selected_columns],
        "validation.csv"
    )

    save_dataset(
        test_df[selected_columns],
        "test.csv"
    )

    metadata = {

        "train": calculate_fraud_statistics(
            train_df,
            "train"
        ),

        "validation": calculate_fraud_statistics(
            validation_df,
            "validation"
        ),

        "test": calculate_fraud_statistics(
            test_df,
            "test"
        ),

        "features": FEATURE_COLUMNS,

        "numerical_features": NUMERICAL_FEATURES,

        "categorical_features": CATEGORICAL_FEATURES,

        "split_method": "chronological",

        "preprocessor_fitted_on": "train_only"

    }

    metadata_path = (
        PROCESSED_DATA_DIR / "metadata.json"
    )

    with open(
        metadata_path,
        "w",
        encoding="utf-8"
    ) as file:

        json.dump(
            metadata,
            file,
            indent=4
        )

    logger.info(
        "Processed train shape: %s",
        X_train_processed.shape
    )

    logger.info(
        "Processed validation shape: %s",
        X_validation_processed.shape
    )

    logger.info(
        "Processed test shape: %s",
        X_test_processed.shape
    )

    logger.info(
        "Preprocessing completed successfully"
    )


if __name__ == "__main__":
    main()