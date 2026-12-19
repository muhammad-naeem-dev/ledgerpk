package com.ledgerpk.user;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

public class UserNotFoundException extends ApiException {

    public UserNotFoundException() {
        super(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "No user with this phone number");
    }
}