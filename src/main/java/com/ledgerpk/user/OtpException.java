package com.ledgerpk.user;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

/** A one-time code that cannot be accepted. */
public class OtpException extends ApiException {

    private OtpException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }

    public static OtpException wrongCode() {
        return new OtpException("OTP_INVALID", "The code is wrong.");
    }

    public static OtpException expired() {
        return new OtpException("OTP_EXPIRED", "This code has expired or was already used. Ask for a new one.");
    }

    public static OtpException tooManyAttempts() {
        return new OtpException("OTP_ATTEMPTS_EXCEEDED", "Too many wrong codes. Ask for a new one.");
    }

    public static OtpException startAgain() {
        return new OtpException("OTP_START_AGAIN", "This request has ended. Please start again.");
    }
}
