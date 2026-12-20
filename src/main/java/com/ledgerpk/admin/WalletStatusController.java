package com.ledgerpk.admin;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Only ADMIN tokens reach this controller (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin/wallets")
public class WalletStatusController {

    private final WalletStatusService walletStatusService;

    public WalletStatusController(WalletStatusService walletStatusService) {
        this.walletStatusService = walletStatusService;
    }

    @PostMapping("/freeze")
    public WalletStatusResponse freeze(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody WalletStatusRequest request) {
        return walletStatusService.freeze(UUID.fromString(jwt.getSubject()), request);
    }

    @PostMapping("/unfreeze")
    public WalletStatusResponse unfreeze(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody WalletStatusRequest request) {
        return walletStatusService.unfreeze(UUID.fromString(jwt.getSubject()), request);
    }
}