-- 1. The ledger is append-only. Once written, a ledger transaction or entry can never be changed or deleted,
--    not even by a bug or a hand-typed SQL command. A mistake is fixed by posting a reversing transaction.
CREATE FUNCTION ledger_is_append_only() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
  RAISE EXCEPTION 'The ledger is append-only: % on % is not allowed. Post a reversing transaction instead.',
    TG_OP, TG_TABLE_NAME;
END;
$$;

CREATE TRIGGER ledger_entries_append_only
  BEFORE UPDATE OR DELETE ON ledger_entries
  FOR EACH ROW EXECUTE FUNCTION ledger_is_append_only();

CREATE TRIGGER ledger_entries_no_truncate
  BEFORE TRUNCATE ON ledger_entries
  FOR EACH STATEMENT EXECUTE FUNCTION ledger_is_append_only();

CREATE TRIGGER ledger_transactions_append_only
  BEFORE UPDATE OR DELETE ON ledger_transactions
  FOR EACH ROW EXECUTE FUNCTION ledger_is_append_only();

CREATE TRIGGER ledger_transactions_no_truncate
  BEFORE TRUNCATE ON ledger_transactions
  FOR EACH STATEMENT EXECUTE FUNCTION ledger_is_append_only();

-- 2. Who received each transfer, so both sides can be found without going through the ledger.
ALTER TABLE transfers ADD COLUMN receiver_user_id UUID REFERENCES users(id);
UPDATE transfers t SET receiver_user_id = a.user_id FROM accounts a WHERE a.id = t.to_account_id;
ALTER TABLE transfers ALTER COLUMN receiver_user_id SET NOT NULL;

-- For the daily limit (money sent today) and the admin's list of a user's transfers.
CREATE INDEX transfers_by_sender_time ON transfers (sender_user_id, created_at);
CREATE INDEX transfers_by_receiver_time ON transfers (receiver_user_id, created_at);

-- 3. Admin reversals. The unique transfer_id means a transfer can be reversed only once.
CREATE TABLE transfer_reversals (
  id                     UUID PRIMARY KEY,
  transfer_id            UUID         NOT NULL UNIQUE REFERENCES transfers(id),
  admin_user_id          UUID         NOT NULL REFERENCES users(id),
  reason                 VARCHAR(200) NOT NULL,
  ledger_transaction_id  UUID         NOT NULL REFERENCES ledger_transactions(id),
  created_at             TIMESTAMPTZ  NOT NULL DEFAULT now()
);
