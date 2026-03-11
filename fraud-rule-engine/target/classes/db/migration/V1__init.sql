CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE transaction_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id VARCHAR(100) NOT NULL UNIQUE,
    customer_id VARCHAR(100) NOT NULL,
    account_id VARCHAR(100) NOT NULL,
    amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    merchant_name VARCHAR(255),
    merchant_category VARCHAR(100),
    category VARCHAR(100),
    country_code VARCHAR(10),
    transaction_date TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX ix_txn_rec_customer ON transaction_records(customer_id);
CREATE INDEX ix_txn_rec_account ON transaction_records(account_id);
CREATE INDEX ix_txn_rec_date ON transaction_records(transaction_date);

CREATE TABLE fraud_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    rule_type VARCHAR(30) NOT NULL,
    description TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    parameters TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE fraud_alerts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_record_id UUID NOT NULL REFERENCES transaction_records(id),
    fraud_rule_id UUID NOT NULL REFERENCES fraud_rules(id),
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    score NUMERIC(5,2) NOT NULL,
    reason TEXT NOT NULL,
    evidence TEXT,
    customer_id VARCHAR(100) NOT NULL,
    account_id VARCHAR(100) NOT NULL,
    reviewer_notes TEXT,
    reviewed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX ix_alert_status ON fraud_alerts(status);
CREATE INDEX ix_alert_severity ON fraud_alerts(severity);
CREATE INDEX ix_alert_customer ON fraud_alerts(customer_id);
CREATE INDEX ix_alert_created ON fraud_alerts(created_at);
