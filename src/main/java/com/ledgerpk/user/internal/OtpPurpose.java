package com.ledgerpk.user.internal;

/** Why a one-time code was sent. A code sent for one purpose cannot be used for another. */
public enum OtpPurpose {
    SIGNUP,
    LOGIN,
    RESET_PASSWORD
}
