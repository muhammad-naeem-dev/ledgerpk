package com.ledgerpk.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final UserService userService;

    public MeController(UserService userService) {
        this.userService = userService;
    }

    /** The user id comes from the verified token, never from the request body. */
    @GetMapping
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.profile(UUID.fromString(jwt.getSubject()));
    }
}