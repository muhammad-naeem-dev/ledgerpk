-- History joins each entry to the other side of its transaction. Postgres does not index foreign keys by itself.
CREATE INDEX ledger_entries_by_transaction ON ledger_entries (transaction_id);