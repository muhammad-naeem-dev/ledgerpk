-- Every user has exactly one wallet. The system account has no user, so it is not affected.
CREATE UNIQUE INDEX one_wallet_per_user ON accounts (user_id) WHERE kind = 'USER_WALLET';