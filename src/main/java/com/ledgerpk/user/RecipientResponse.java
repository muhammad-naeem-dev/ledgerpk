package com.ledgerpk.user;

/** Who a phone number belongs to, shown to a sender before they confirm. */
public record RecipientResponse(String phone, String fullName) {
}