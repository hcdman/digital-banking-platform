CREATE SEQUENCE bank_account_number_seq START WITH 100000000001 INCREMENT BY 1;

CREATE TABLE auth_users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER','OPERATOR','ADMIN')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE','SUSPENDED')),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE customers (
    id UUID PRIMARY KEY,
    customer_no VARCHAR(32) NOT NULL UNIQUE,
    auth_user_id UUID NOT NULL UNIQUE REFERENCES auth_users(id),
    customer_type VARCHAR(20) NOT NULL CHECK (customer_type IN ('PERSON','BUSINESS')),
    full_name VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE','SUSPENDED','CLOSED')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE ledger_accounts (
    id UUID PRIMARY KEY,
    account_code VARCHAR(40) NOT NULL UNIQUE,
    account_type VARCHAR(30) NOT NULL CHECK (account_type IN ('CUSTOMER_LIABILITY','CASH_ASSET')),
    currency_code CHAR(3) NOT NULL,
    normal_side VARCHAR(6) NOT NULL CHECK (normal_side IN ('DEBIT','CREDIT')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','ACTIVE','FROZEN','CLOSED')),
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (id, currency_code)
);

CREATE TABLE bank_accounts (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES customers(id),
    ledger_account_id UUID NOT NULL UNIQUE REFERENCES ledger_accounts(id),
    account_no VARCHAR(32) NOT NULL UNIQUE,
    currency_code CHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','ACTIVE','FROZEN','CLOSED')),
    posted_balance_minor BIGINT NOT NULL DEFAULT 0 CHECK (posted_balance_minor >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    FOREIGN KEY (ledger_account_id, currency_code) REFERENCES ledger_accounts(id, currency_code)
);

CREATE UNIQUE INDEX uq_customer_open_currency_account
    ON bank_accounts(customer_id, currency_code) WHERE status <> 'CLOSED';
CREATE INDEX ix_bank_accounts_customer_created ON bank_accounts(customer_id, created_at DESC);

CREATE TABLE audit_records (
    id UUID PRIMARY KEY,
    actor VARCHAR(120) NOT NULL,
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(80) NOT NULL,
    target_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_audit_target_created ON audit_records(target_type, target_id, created_at DESC);
