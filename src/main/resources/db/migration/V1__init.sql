-- Money is stored in paisa (BIGINT). Rs 12.50 = 1250.

CREATE TABLE users (
  id             UUID PRIMARY KEY,
  phone          VARCHAR(13)  NOT NULL UNIQUE,
  full_name      VARCHAR(100) NOT NULL,
  password_hash  VARCHAR(100) NOT NULL,
  role           VARCHAR(10)  NOT NULL DEFAULT 'USER',
  created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE accounts (
  id              UUID PRIMARY KEY,
  user_id         UUID REFERENCES users(id),
  kind            VARCHAR(12) NOT NULL,
  normal_balance  VARCHAR(6)  NOT NULL,
  posted_debits   BIGINT NOT NULL DEFAULT 0,
  posted_credits  BIGINT NOT NULL DEFAULT 0,
  status          VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (kind <> 'USER_WALLET' OR posted_debits <= posted_credits)
);

CREATE TABLE ledger_transactions (
  id           UUID PRIMARY KEY,
  description  VARCHAR(140),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE ledger_entries (
  id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  transaction_id  UUID   NOT NULL REFERENCES ledger_transactions(id),
  account_id      UUID   NOT NULL REFERENCES accounts(id),
  direction       VARCHAR(6) NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
  amount          BIGINT NOT NULL CHECK (amount > 0),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ledger_entries_by_account ON ledger_entries (account_id, id);

CREATE TABLE transfers (
  id                     UUID PRIMARY KEY,
  sender_user_id         UUID   NOT NULL REFERENCES users(id),
  idempotency_key        UUID   NOT NULL,
  request_hash           CHAR(64) NOT NULL,
  from_account_id        UUID   NOT NULL REFERENCES accounts(id),
  to_account_id          UUID   NOT NULL REFERENCES accounts(id),
  amount                 BIGINT NOT NULL CHECK (amount > 0),
  status                 VARCHAR(10) NOT NULL,
  failure_code           VARCHAR(40),
  ledger_transaction_id  UUID REFERENCES ledger_transactions(id),
  created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (sender_user_id, idempotency_key),
  CHECK (from_account_id <> to_account_id)
);

-- The platform's cash account. Top-ups are debited from here.
INSERT INTO accounts (id, kind, normal_balance)
VALUES ('00000000-0000-0000-0000-000000000001', 'SYSTEM', 'DEBIT');