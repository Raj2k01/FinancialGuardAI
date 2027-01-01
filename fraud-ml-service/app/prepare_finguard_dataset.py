import logging
from pathlib import Path

import numpy as np
import pandas as pd


# =====================================================
# CONFIGURATION
# =====================================================

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)s | %(message)s"
)

logger = logging.getLogger(__name__)

BASE_DIR = Path(__file__).resolve().parent.parent

RAW_DATA_PATH = (
    BASE_DIR / "data" / "raw" / "Paysim_transaction_dataset.csv"
)

OUTPUT_DIR = (
    BASE_DIR / "data" / "processed" / "finguard"
)

FEATURE_COLUMNS = [
    "amount",
    "transactionsLast1h",
    "amountLast24h",
    "isNewDestination"
]

TARGET_COLUMN = "isFraud"

REQUIRED_COLUMNS = [
    "step",
    "type",
    "amount",
    "nameOrig",
    "nameDest",
    "isFraud"
]


# =====================================================
# 1. LOAD DATASET
# =====================================================

def load_dataset():

    logger.info("Loading PaySim dataset")

    if not RAW_DATA_PATH.exists():
        raise FileNotFoundError(
            f"PaySim dataset not found: {RAW_DATA_PATH}"
        )

    df = pd.read_csv(
        RAW_DATA_PATH,
        usecols=REQUIRED_COLUMNS,
        dtype={
            "step": "int32",
            "type": "category",
            "amount": "float64",
            "nameOrig": "string",
            "nameDest": "string",
            "isFraud": "int8"
        }
    )

    logger.info(
        "Dataset loaded: %s rows",
        len(df)
    )

    return df


# =====================================================
# 2. VALIDATE DATASET
# =====================================================

def validate_dataset(df):

    if df.empty:
        raise ValueError("Dataset is empty")

    if df[REQUIRED_COLUMNS].isna().any().any():
        raise ValueError(
            "Required columns contain missing values"
        )

    if not df["isFraud"].isin([0, 1]).all():
        raise ValueError(
            "Fraud labels must be 0 or 1"
        )

    if (df["step"] < 0).any():
        raise ValueError(
            "Transaction step cannot be negative"
        )

    if not np.isfinite(df["amount"]).all():
        raise ValueError(
            "Transaction amounts must be finite"
        )

    if (df["amount"] < 0).any():
        raise ValueError(
            "Transaction amount cannot be negative"
        )

    logger.info("Dataset validation successful")


# =====================================================
# 3. HISTORICAL FEATURE ENGINEERING
# =====================================================

def engineer_features(df):

    logger.info(
        "Starting historical feature engineering"
    )

    df = df.sort_values(
        "step",
        kind="stable"
    ).reset_index(drop=True)

    # ---------------------------------------------
    # A. Aggregate transactions per sender/hour
    # ---------------------------------------------

    hourly = (
        df.groupby(
            ["nameOrig", "step"],
            observed=True,
            sort=False
        )
        .agg(
            hourlyCount=("amount", "size"),
            hourlyAmount=("amount", "sum")
        )
        .reset_index()
    )

    # ---------------------------------------------
    # B. Transactions in immediately previous hour
    # ---------------------------------------------

    previous_hour = hourly[
        ["nameOrig", "step", "hourlyCount"]
    ].copy()

    previous_hour["step"] += 1

    previous_hour = previous_hour.rename(
        columns={
            "hourlyCount": "transactionsLast1h"
        }
    )

    df = df.merge(
        previous_hour,
        on=["nameOrig", "step"],
        how="left",
        validate="many_to_one",
        sort=False
    )

    df["transactionsLast1h"] = (
        df["transactionsLast1h"]
        .fillna(0)
        .astype("int32")
    )

    # ---------------------------------------------
    # C. Amount in previous 24 hours
    # ---------------------------------------------

    hourly = hourly.sort_values(
        ["nameOrig", "step"],
        kind="stable"
    )

    hourly["cumulativeAmount"] = (
        hourly.groupby(
            "nameOrig",
            sort=False
        )["hourlyAmount"].cumsum()
    )

    cumulative = hourly[
        ["nameOrig", "step", "cumulativeAmount"]
    ].copy()

    # Cumulative total through the previous hour.
    # For transaction step s, include steps <= s-1.

    upper = df[
        ["nameOrig", "step"]
    ].copy()

    upper["lookupStep"] = upper["step"] - 1
    upper["_row"] = np.arange(len(upper))

    # Cumulative total through step s-25.
    # Subtract this to retain steps s-24 ... s-1.

    lower = df[
        ["nameOrig", "step"]
    ].copy()

    lower["lookupStep"] = lower["step"] - 25
    lower["_row"] = np.arange(len(lower))

    lookup = cumulative.rename(
        columns={"step": "lookupStep"}
    )

    # merge_asof requires globally sorted lookup keys.

    lookup = lookup.sort_values(
        "lookupStep",
        kind="stable"
    )

    def lookup_cumulative(requests):

        requests = requests.sort_values(
            "lookupStep",
            kind="stable"
        )

        result = pd.merge_asof(
            requests,
            lookup,
            on="lookupStep",
            by="nameOrig",
            direction="backward",
            allow_exact_matches=True
        )

        return (
            result.sort_values("_row")[
                "cumulativeAmount"
            ]
            .fillna(0)
            .to_numpy()
        )

    upper_total = lookup_cumulative(upper)
    lower_total = lookup_cumulative(lower)

    df["amountLast24h"] = (
        upper_total - lower_total
    )

    df["amountLast24h"] = (
        df["amountLast24h"]
        .clip(lower=0)
    )

    # ---------------------------------------------
    # D. New destination indicator
    # ---------------------------------------------

    first_seen = (
        df.groupby(
            ["nameOrig", "nameDest"],
            observed=True,
            sort=False
        )["step"]
        .transform("min")
    )

    # A destination first seen in the current hour
    # is considered new for that hour.

    df["isNewDestination"] = (
        df["step"] == first_seen
    ).astype("int8")

    logger.info(
        "Feature engineering completed"
    )

    return df


# =====================================================
# 4. CHRONOLOGICAL SPLIT
# =====================================================

def chronological_split(df):

    logger.info(
        "Creating chronological data splits"
    )

    df = df.sort_values(
        "step",
        kind="stable"
    ).reset_index(drop=True)

    total = len(df)

    train_end = int(total * 0.70)
    validation_end = int(total * 0.85)

    steps = df["step"].to_numpy()

    # Keep transactions from the same hour together.

    while (
        train_end < total
        and steps[train_end] == steps[train_end - 1]
    ):
        train_end += 1

    while (
        validation_end < total
        and steps[validation_end] == steps[validation_end - 1]
    ):
        validation_end += 1

    if not (
        0 < train_end < validation_end < total
    ):
        raise ValueError(
            "Unable to create chronological splits"
        )

    train = df.iloc[:train_end].copy()

    validation = df.iloc[
        train_end:validation_end
    ].copy()

    test = df.iloc[
        validation_end:
    ].copy()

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
# 5. SAVE DATASETS
# =====================================================

def save_dataset(df, filename):

    OUTPUT_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    output_path = OUTPUT_DIR / filename

    columns = (
        ["step"]
        + FEATURE_COLUMNS
        + [TARGET_COLUMN]
    )

    df[columns].to_csv(
        output_path,
        index=False
    )

    logger.info(
        "Saved dataset: %s",
        output_path
    )


# =====================================================
# 6. LOG DATASET STATISTICS
# =====================================================

def log_statistics(name, df):

    fraud_count = int(
        df[TARGET_COLUMN].sum()
    )

    fraud_rate = (
        fraud_count / len(df) * 100
    )

    logger.info(
        "%s: rows=%s, fraud=%s, fraud_rate=%.4f%%",
        name,
        len(df),
        fraud_count,
        fraud_rate
    )


# =====================================================
# 7. MAIN
# =====================================================

def main():

    logger.info(
        "Starting FinGuard PaySim preprocessing"
    )

    df = load_dataset()

    validate_dataset(df)

    df = engineer_features(df)

    train, validation, test = (
        chronological_split(df)
    )

    for name, dataset in [
        ("train", train),
        ("validation", validation),
        ("test", test)
    ]:

        log_statistics(name, dataset)

        if dataset[TARGET_COLUMN].nunique() != 2:
            raise ValueError(
                f"{name} does not contain both fraud classes"
            )

    save_dataset(train, "train.csv")
    save_dataset(validation, "validation.csv")
    save_dataset(test, "test.csv")

    logger.info(
        "FinGuard PaySim preprocessing completed successfully"
    )


if __name__ == "__main__":
    main()