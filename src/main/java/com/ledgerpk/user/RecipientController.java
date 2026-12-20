package com.ledgerpk.user;

import com.ledgerpk.security.RateLimits;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Logged-in users only (see SecurityConfig): lets a sender check whose number they typed. */
@RestController
public class RecipientController {

    private final UserService userService;
    private final RateLimits rateLimits;

    public RecipientController(UserService userService, RateLimits rateLimits) {
        this.userService = userService;
        this.rateLimits = rateLimits;
    }

    @GetMapping("/api/v1/recipients")
    public RecipientResponse find(@AuthenticationPrincipal Jwt jwt, @RequestParam("phone") String phone) {
        rateLimits.checkRecipientLookup(UUID.fromString(jwt.getSubject()));
        return userService.recipientByPhone(phone);
    }
}
