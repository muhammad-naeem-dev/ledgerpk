package com.ledgerpk.notification;

import com.ledgerpk.admin.TopUpCompleted;
import com.ledgerpk.notification.internal.NotificationStore;
import com.ledgerpk.transfer.TransferCompleted;
import com.ledgerpk.transfer.TransferReversed;
import com.ledgerpk.user.UserService;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Runs in the background after the money has moved, in its own transaction.
 * If it fails, the event stays in the outbox and is tried again later.
 */
@Component
public class NotificationListener {

    private final NotificationStore store;
    private final UserService users;

    public NotificationListener(NotificationStore store, UserService users) {
        this.store = store;
        this.users = users;
    }

    @ApplicationModuleListener
    public void on(TransferCompleted event) {
        String sender = users.fullNameOf(event.senderUserId());
        store.add(event.receiverUserId(), event.transferId(),
                "You received " + rupees(event.amount()) + " from " + sender);
    }

    @ApplicationModuleListener
    public void on(TopUpCompleted event) {
        store.add(event.userId(), event.topUpId(), rupees(event.amount()) + " was added to your wallet");
    }

    @ApplicationModuleListener
    public void on(TransferReversed event) {
        String amount = rupees(event.amount());
        store.add(event.senderUserId(), event.reversalId(), amount + " from a reversed transfer was returned to your wallet");
        store.add(event.receiverUserId(), event.reversalId(),
                amount + " was taken back from your wallet because a transfer to you was reversed");
    }

    /** 20000 paisa → "Rs 200", 20050 → "Rs 200.50". */
    static String rupees(long paisa) {
        return paisa % 100 == 0
                ? String.format(Locale.ROOT, "Rs %,d", paisa / 100)
                : String.format(Locale.ROOT, "Rs %,d.%02d", paisa / 100, paisa % 100);
    }
}