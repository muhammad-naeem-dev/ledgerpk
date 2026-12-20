package com.ledgerpk.user;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

/** The message says what is wrong, so the user knows what to change. */
public class WeakPasswordException extends ApiException {

    public WeakPasswordException(String message) {
        super(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD", message);
    }
}
