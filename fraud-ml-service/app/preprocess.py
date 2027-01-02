import logging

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
    RAW_DATA_PATH,
    PROCESSED_DATA_DIR,
    FEATURE_COLUMNS,
    NUMERICAL_FEATURES,
    CATEGORICAL_FEATURES,
    TARGET_COLUMN,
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

    df = pd.read_csv(
        RAW_DATA_PATH,
        low_memory=False
    )

    logger.info(
        "Dataset loaded: %s rows, %s columns",
        df.shape[0],
        df.shape[1]
    )

    return df


# =====================================================
# 2. VALIDATE DATASET
# =====================================================

def validate_dataset(df):

    required_columns = (
        FEATURE_COLUMNS
        + [
            TARGET_COLUMN,
            "TransactionDT"
        ]
    )

    missing_columns = [
        column
        for column in required_columns
        if column not in df.columns
    ]

    if missing_columns:

        raise ValueError(
            f"Missing required columns: {missing_columns}"
        )

    if df.empty:

        raise ValueError(
            "Dataset is empty"
        )

    if df[TARGET_COLUMN].isna().any():

        raise ValueError(
            "Fraud labels contain missing values"
        )

    if not df[TARGET_COLUMN].isin([0, 1]).all():

        raise ValueError(
            "Fraud labels must contain only 0 and 1"
        )

    if df["TransactionDT"].isna().any():

        raise ValueError(
            "TransactionDT contains missing values"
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

    df = df.copy()

    # Numerical features
    for column in NUMERICAL_FEATURES:

        df[column] = pd.to_numeric(
            df[column],
            errors="coerce"
        )

        df[column] = df[column].replace(
            [np.inf, -np.inf],
            np.nan
        )

    # Categorical features
    for column in CATEGORICAL_FEATURES:

        df[column] = (
            df[column]
            .astype("string")
            .fillna("MISSING")
            .astype(str)
        )

    return df


# =====================================================
# 4. CHRONOLOGICAL DATA SPLIT
# =====================================================

def chronological_split(df):

    logger.info(
        "Performing chronological split"
    )

    df = df.sort_values(
        "TransactionDT",
        kind="stable"
    ).reset_index(drop=True)

    total_rows = len(df)

    train_end = int(total_rows * 0.70)
    validation_end = int(total_rows * 0.85)

    # Keep identical timestamps together.
    # This prevents the same timestamp from
    # appearing on both sides of a split.

    timestamps = df["TransactionDT"].to_numpy()

    while (
        train_end < total_rows
        and timestamps[train_end] == timestamps[train_end - 1]
    ):
        train_end += 1

    while (
        validation_end < total_rows
        and timestamps[validation_end] == timestamps[validation_end - 1]
    ):
        validation_end += 1

    if not (
        0 < train_end < validation_end < total_rows
    ):
        raise ValueError(
            "Unable to create nonempty chronological splits"
        )

    train_df = df.iloc[:train_end].copy()

    validation_df = df.iloc[
        train_end:validation_end
    ].copy()

    test_df = df.iloc[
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
# 5. BUILD PREPROCESSING PIPELINE
# =====================================================

def build_preprocessor():

    logger.info(
        "Building preprocessing pipeline"
    )

    numerical_pipeline = Pipeline([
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
    ])

    categorical_pipeline = Pipeline([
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
    ])

    preprocessor = ColumnTransformer(
        transformers=[
            (
                "num",
                numerical_pipeline,
                NUMERICAL_FEATURES
            ),
            (
                "cat",
                categorical_pipeline,
                CATEGORICAL_FEATURES
            )
        ],
        sparse_threshold=1.0
    )

    return preprocessor


# =====================================================
# 6. SAVE PROCESSED DATASETS
# =====================================================

def save_dataset(df, filename):

    PROCESSED_DATA_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    output_path = (
        PROCESSED_DATA_DIR / filename
    )

    columns_to_save = (
        FEATURE_COLUMNS + [TARGET_COLUMN]
    )

    df[columns_to_save].to_csv(
        output_path,
        index=False
    )

    logger.info(
        "Saved dataset: %s",
        output_path
    )


# =====================================================
# 7. DATASET STATISTICS
# =====================================================

def log_dataset_statistics(name, df):

    total = len(df)

    fraud_count = int(
        df[TARGET_COLUMN].sum()
    )

    fraud_rate = (
        fraud_count / total * 100
        if total > 0
        else 0
    )

    logger.info(
        "%s: rows=%s, fraud=%s, fraud_rate=%.4f%%",
        name,
        total,
        fraud_count,
        fraud_rate
    )


# =====================================================
# 8. MAIN PREPROCESSING
# =====================================================

def main():

    logger.info(
        "Starting FinGuard AI preprocessing"
    )

    # Step 1: Load dataset
    df = load_dataset()

    # Step 2: Validate dataset
    validate_dataset(df)

    # Step 3: Prepare features
    df = prepare_features(df)

    # Step 4: Chronological split
    train_df, validation_df, test_df = (
        chronological_split(df)
    )

    # Step 5: Save raw feature datasets.
    # Do NOT fit the preprocessor here.
    # train.py handles fitting within CV folds.

    save_dataset(
        train_df,
        "train.csv"
    )

    save_dataset(
        validation_df,
        "validation.csv"
    )

    save_dataset(
        test_df,
        "test.csv"
    )

    # Step 6: Log statistics
    log_dataset_statistics(
        "train",
        train_df
    )

    log_dataset_statistics(
        "validation",
        validation_df
    )

    log_dataset_statistics(
        "test",
        test_df
    )

    logger.info(
        "Preprocessing completed successfully"
    )


if __name__ == "__main__":
    main()