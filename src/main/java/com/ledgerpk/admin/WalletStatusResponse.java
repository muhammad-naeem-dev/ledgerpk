package com.ledgerpk.admin;

import java.util.UUID;

/** changed is false when the wallet was already in that status. */
public record WalletStatusResponse(UUID walletId, String status, boolean changed) {
}