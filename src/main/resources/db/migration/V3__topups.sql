-- Every admin top-up, kept for audit. The unique key stops the same request from adding money twice.
CREATE TABLE topups (
  id                     UUID PRIMARY KEY,
  admin_user_id          UUID   NOT NULL REFERENCES users(id),
  wallet_id              UUID   NOT NULL REFERENCES accounts(id),
  amount                 BIGINT NOT NULL CHECK (amount > 0),
  idempotency_key        VARCHAR(64) NOT NULL,
  ledger_transaction_id  UUID REFERENCES ledger_transactions(id),
  created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (admin_user_id, idempotency_key)
);