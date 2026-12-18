package com.ledgerpk.user;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

public class PhoneAlreadyRegisteredException extends ApiException {

    public PhoneAlreadyRegisteredException() {
        super(HttpStatus.CONFLICT, "PHONE_ALREADY_REGISTERED", "This phone number is already registered");
    }
}