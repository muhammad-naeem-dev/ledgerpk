package com.ledgerpk.transfer;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

public class ReversalRejectedException extends ApiException {

    private ReversalRejectedException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }

    static ReversalRejectedException notReversible() {
        return new ReversalRejectedException(HttpStatus.CONFLICT, "NOT_REVERSIBLE",
                "Only a transfer that moved money can be reversed.");
    }

    static ReversalRejectedException alreadyReversed() {
        return new ReversalRejectedException(HttpStatus.CONFLICT, "ALREADY_REVERSED", "This transfer was already reversed.");
    }

    /** The ledger refused to move the money back, e.g. INSUFFICIENT_FUNDS when the receiver has spent it. */
    static ReversalRejectedException couldNotMove(String reason) {
        return new ReversalRejectedException(HttpStatus.valueOf(422), reason,
                "The money could not be moved back: " + reason);
    }
}
