package com.ledgerpk.shared;

/** Keeps full phone numbers out of logs. */
public final class PhoneMask {

    private PhoneMask() {
    }

    /** +923001234567 becomes +92300****567. */
    public static String mask(String phone) {
        if (phone == null || phone.length() < 10) {
            return "****";
        }
        return phone.substring(0, 6) + "****" + phone.substring(phone.length() - 3);
    }
}
