package com.ledgerpk.transfer;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

public class CannotSendToSelfException extends ApiException {

    public CannotSendToSelfException() {
        super(HttpStatus.BAD_REQUEST, "CANNOT_SEND_TO_SELF", "You cannot send money to your own wallet");
    }
}