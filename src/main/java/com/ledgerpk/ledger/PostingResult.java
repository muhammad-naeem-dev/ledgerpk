package com.ledgerpk.ledger;

import java.util.UUID;

/** The outcome of Ledger.post(). A business rejection is a value, not an exception. */
public sealed interface PostingResult {

    record Posted(UUID transactionId) implements PostingResult {
    }

    record Rejected(Reason reason) implements PostingResult {
    }

    enum Reason {
        ACCOUNT_NOT_FOUND,
        ACCOUNT_FROZEN,
        INSUFFICIENT_FUNDS
    }
}