CREATE TABLE fraud_assessments (

    id UUID PRIMARY KEY,

    transaction_id UUID NOT NULL,

    risk_score INTEGER NOT NULL,

    risk_level VARCHAR(20) NOT NULL,

    assessed_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_fraud_assessment_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES transactions(id),

    CONSTRAINT chk_fraud_risk_score
        CHECK (risk_score BETWEEN 0 AND 100),

    CONSTRAINT chk_fraud_risk_level
        CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH'))

);


CREATE TABLE fraud_assessment_rules (

    assessment_id UUID NOT NULL,

    rule_type VARCHAR(50) NOT NULL,

    CONSTRAINT fk_fraud_rule_assessment
        FOREIGN KEY (assessment_id)
        REFERENCES fraud_assessments(id),

    CONSTRAINT pk_fraud_assessment_rules
        PRIMARY KEY (assessment_id, rule_type),

    CONSTRAINT chk_fraud_rule_type
        CHECK (
            rule_type IN (
                'HIGH_AMOUNT',
                'VERY_HIGH_AMOUNT',
                'NEW_ACCOUNT',
                'HIGH_VELOCITY'
            )
        )

);

CREATE INDEX idx_fraud_assessment_transaction
ON fraud_assessments(transaction_id);

CREATE INDEX idx_fraud_assessment_transaction_time
ON fraud_assessments(transaction_id, assessed_at DESC);