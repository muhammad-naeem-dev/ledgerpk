-- Audit trail: every freeze and unfreeze, who did it and why.
CREATE TABLE wallet_status_changes (
  id             UUID PRIMARY KEY,
  wallet_id      UUID NOT NULL REFERENCES accounts(id),
  admin_user_id  UUID NOT NULL REFERENCES users(id),
  new_status     VARCHAR(10)  NOT NULL CHECK (new_status IN ('ACTIVE', 'FROZEN')),
  reason         VARCHAR(200) NOT NULL,
  created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);