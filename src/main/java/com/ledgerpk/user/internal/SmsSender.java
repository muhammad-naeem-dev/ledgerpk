package com.ledgerpk.user.internal;

/** Sends a text message. Only a fake exists for now; a real provider would be another implementation. */
public interface SmsSender {

    void send(String phone, String text);
}
