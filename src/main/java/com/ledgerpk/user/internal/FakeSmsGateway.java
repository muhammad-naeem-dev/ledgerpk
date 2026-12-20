package com.ledgerpk.user.internal;

import com.ledgerpk.shared.PhoneMask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Deque;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Stands in for a real SMS provider: it writes each message to the log and keeps the last 100 in memory.
 * The money in LedgerPK is not real, so neither are the text messages.
 */
@Component
public class FakeSmsGateway implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(FakeSmsGateway.class);
    private static final int KEEP = 100;

    private final Deque<Message> recent = new ConcurrentLinkedDeque<>();

    @Override
    public void send(String phone, String text) {
        log.info("[FAKE SMS] to {}: {}", PhoneMask.mask(phone), text);
        recent.addFirst(new Message(phone, text, Instant.now()));
        while (recent.size() > KEEP) {
            recent.pollLast();
        }
    }

    /** The newest message sent to this phone. Tests read codes from here. */
    public Optional<String> latestTextTo(String phone) {
        return recent.stream()
                .filter(message -> message.phone().equals(phone))
                .map(Message::text)
                .findFirst();
    }

    private record Message(String phone, String text, Instant sentAt) {
    }
}
