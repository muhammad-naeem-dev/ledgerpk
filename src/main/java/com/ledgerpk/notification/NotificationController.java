package com.ledgerpk.notification;

import com.ledgerpk.notification.internal.NotificationStore;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class NotificationController {

    private final NotificationStore store;

    public NotificationController(NotificationStore store) {
        this.store = store;
    }

    /** The 20 newest notifications of the logged-in user. */
    @GetMapping("/api/v1/me/notifications")
    public List<NotificationItem> latest(@AuthenticationPrincipal Jwt jwt) {
        return store.latestFor(UUID.fromString(jwt.getSubject()), 20);
    }
}