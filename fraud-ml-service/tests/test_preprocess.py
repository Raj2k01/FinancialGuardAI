import numpy as np
import pandas as pd

from app.config import FEATURE_COLUMNS
from app.preprocess import (
    build_preprocessor,
    chronological_split,
    prepare_features,
)


def test_preprocessor_handles_missing_values():

    df = pd.DataFrame({
        "TransactionAmt": [100, 200, np.nan, 400],
        "card1": [1001, 1002, 1003, 1004],
        "C1": [1, 2, np.nan, 4],
        "D1": [10, 20, 30, 40],
        "ProductCD": ["W", "C", "W", "R"],
        "card4": ["visa", "mastercard", None, "visa"],
        "P_emaildomain": [
            "gmail.com",
            None,
            "yahoo.com",
            "gmail.com"
        ]
    })

    df = prepare_features(df)

    preprocessor = build_preprocessor()

    result = preprocessor.fit_transform(
        df[FEATURE_COLUMNS]
    )

    assert result.shape[0] == 4

    assert np.isfinite(
        result.toarray()
        if hasattr(result, "toarray")
        else result
    ).all()


def test_chronological_split():

    rows = 100

    df = pd.DataFrame({
        "TransactionID": range(rows),
        "TransactionDT": range(rows),
        "isFraud": [0, 1] * 50
    })

    train, validation, test = chronological_split(df)

    assert len(train) == 70

    assert len(validation) == 15

    assert len(test) == 15

    assert (
        train["TransactionDT"].max()
        < validation["TransactionDT"].min()
    )

    assert (
        validation["TransactionDT"].max()
        < test["TransactionDT"].min()
    )