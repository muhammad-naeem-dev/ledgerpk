package com.ledgerpk.user;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

/** Same message for a wrong phone and a wrong password, so nobody can find out which phones are registered. */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Phone number or password is wrong");
    }
}