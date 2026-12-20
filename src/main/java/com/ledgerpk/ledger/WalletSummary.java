package com.ledgerpk.ledger;

import java.util.UUID;

/** A user's wallet at a glance. Balance is in paisa. */
public record WalletSummary(UUID walletId, long balance, boolean frozen) {
}
