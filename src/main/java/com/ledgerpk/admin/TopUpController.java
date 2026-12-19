package com.ledgerpk.admin;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Only ADMIN tokens reach this controller (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin/topups")
public class TopUpController {

    private final TopUpService topUpService;

    public TopUpController(TopUpService topUpService) {
        this.topUpService = topUpService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TopUpResponse topUp(@AuthenticationPrincipal Jwt jwt,
                               @RequestHeader("Idempotency-Key") String idempotencyKey,
                               @Valid @RequestBody TopUpRequest request) {
        return topUpService.topUp(UUID.fromString(jwt.getSubject()), idempotencyKey, request);
    }
}