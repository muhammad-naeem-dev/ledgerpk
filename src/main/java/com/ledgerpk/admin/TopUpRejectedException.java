package com.ledgerpk.admin;

import com.ledgerpk.ledger.PostingResult;
import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

public class TopUpRejectedException extends ApiException {

    public TopUpRejectedException(PostingResult.Reason reason) {
        super(HttpStatus.CONFLICT, reason.name(), "Top-up was rejected: " + reason.name());
    }
}