package com.ledgerpk.user;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

/** 400, not 401: the user is logged in, only the current password they typed is wrong. */
public class WrongPasswordException extends ApiException {

    public WrongPasswordException() {
        super(HttpStatus.BAD_REQUEST, "WRONG_PASSWORD", "Your current password is wrong.");
    }
}
