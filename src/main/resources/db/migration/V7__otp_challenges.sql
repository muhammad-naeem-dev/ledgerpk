-- One-time codes sent by SMS: to verify the phone at signup, as the second step of login, and to reset a password.
-- A signup keeps the new user's details here until the code is right; only then is the user created.
CREATE TABLE otp_challenges (
  id                     UUID PRIMARY KEY,
  purpose                VARCHAR(20)  NOT NULL,
  phone                  VARCHAR(13)  NOT NULL,
  user_id                UUID REFERENCES users(id),   -- empty for a signup: the user does not exist yet
  pending_full_name      VARCHAR(100),                -- signup only
  pending_password_hash  VARCHAR(100),                -- signup only, already a BCrypt hash
  code_hash              CHAR(64)     NOT NULL,       -- HMAC-SHA256 of the code, never the code itself
  attempts               INT          NOT NULL DEFAULT 0,
  sends                  INT          NOT NULL DEFAULT 0,
  last_sent_at           TIMESTAMPTZ  NOT NULL,
  expires_at             TIMESTAMPTZ  NOT NULL,
  used_at                TIMESTAMPTZ,
  created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
  CONSTRAINT otp_purpose_valid CHECK (purpose IN ('SIGNUP', 'LOGIN', 'RESET_PASSWORD'))
);

CREATE INDEX otp_challenges_created_at ON otp_challenges (created_at);
