package com.ledgerpk.user;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Logged-in users only (see SecurityConfig): lets a sender check whose number they typed. */
@RestController
public class RecipientController {

    private final UserService userService;

    public RecipientController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/api/v1/recipients")
    public RecipientResponse find(@RequestParam("phone") String phone) {
        return userService.recipientByPhone(phone);
    }
}