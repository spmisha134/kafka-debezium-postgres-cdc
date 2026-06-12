CREATE TABLE transaction_audit (
    event_id TEXT PRIMARY KEY,
    transaction_id TEXT NOT NULL,
    user_id TEXT NOT NULL,
    account_id TEXT,
    merchant_id TEXT,
    event_type TEXT NOT NULL,
    transaction_status TEXT NOT NULL,
    amount_minor BIGINT NOT NULL,
    currency TEXT NOT NULL,
    country_code TEXT,
    risk_score INTEGER NOT NULL,
    event_time TIMESTAMPTZ NOT NULL,
    ingested_at TIMESTAMPTZ NOT NULL
);
