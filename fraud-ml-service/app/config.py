from pathlib import Path

# =====================================================
# PROJECT PATHS
# =====================================================

BASE_DIR = Path(__file__).resolve().parent.parent

DATA_DIR = BASE_DIR / "data"

RAW_DATA_DIR = DATA_DIR / "raw"

PROCESSED_DATA_DIR = DATA_DIR / "processed"

MODEL_DIR = BASE_DIR / "models"

# =====================================================
# DATASET PATHS
# =====================================================

TRANSACTION_DATA_PATH = (
    RAW_DATA_DIR / "train_transaction.csv"
)

IDENTITY_DATA_PATH = (
    RAW_DATA_DIR / "train_identity.csv"
)

# =====================================================
# MODEL ARTIFACT PATHS
# =====================================================

PREPROCESSOR_PATH = (
    MODEL_DIR / "preprocessor.joblib"
)

MODEL_PATH = (
    MODEL_DIR / "fraud_model.joblib"
)

MODEL_METADATA_PATH = (
    MODEL_DIR / "model_metadata.json"
)

# =====================================================
# DATASET COLUMNS
# =====================================================

TARGET_COLUMN = "isFraud"

TRANSACTION_ID_COLUMN = "TransactionID"

TIME_COLUMN = "TransactionDT"

# =====================================================
# NUMERICAL FEATURES
# =====================================================

NUMERICAL_FEATURES = [

    "TransactionAmt",

    "card1",
    "card2",
    "card3",
    "card5",

    "addr1",
    "addr2",

    "C1",
    "C2",
    "C3",
    "C4",
    "C5",

    "D1",
    "D2",
    "D3",
    "D4"

]

# =====================================================
# CATEGORICAL FEATURES
# =====================================================

CATEGORICAL_FEATURES = [

    "ProductCD",

    "card4",
    "card6",

    "P_emaildomain",
    "R_emaildomain"

]

FEATURE_COLUMNS = (
    NUMERICAL_FEATURES + CATEGORICAL_FEATURES
)

# =====================================================
# DATASET SPLIT
# =====================================================

TRAIN_RATIO = 0.70

VALIDATION_RATIO = 0.15

TEST_RATIO = 0.15

RANDOM_STATE = 42

# =====================================================
# MODEL CONFIGURATION
# =====================================================

MODEL_VERSION = "1.1.0"

MIN_PRECISION = 0.30

# =====================================================
# HYPERPARAMETER TUNING
# =====================================================

TUNING_ITERATIONS = 12

CV_SPLITS = 3

# Limit parallel workers to avoid excessive
# memory usage on a development machine.
TUNING_JOBS = 2

# =====================================================
# FASTAPI CONFIGURATION
# =====================================================

API_HOST = "127.0.0.1"

API_PORT = 8000