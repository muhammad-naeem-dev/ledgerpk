package com.ledgerpk.admin;

import com.ledgerpk.transfer.ReversalResponse;
import com.ledgerpk.transfer.ReversalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Admins only (see SecurityConfig): look at a user's transfers and reverse one. */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminTransferController {

    private final AdminTransferService adminTransfers;
    private final ReversalService reversals;

    public AdminTransferController(AdminTransferService adminTransfers, ReversalService reversals) {
        this.adminTransfers = adminTransfers;
        this.reversals = reversals;
    }

    @GetMapping("/users/{userId}/transfers")
    public List<AdminTransferRow> transfersOf(@PathVariable UUID userId) {
        return adminTransfers.recentOf(userId);
    }

    @PostMapping("/transfers/{transferId}/reversal")
    @ResponseStatus(HttpStatus.CREATED)
    public ReversalResponse reverse(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID transferId,
                                    @Valid @RequestBody ReversalRequest request) {
        return reversals.reverse(transferId, UUID.fromString(jwt.getSubject()), request.reason());
    }
}
