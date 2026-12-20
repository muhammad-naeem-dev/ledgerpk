package com.ledgerpk.admin;

import com.ledgerpk.admin.internal.WalletStatusChange;
import com.ledgerpk.admin.internal.WalletStatusChangeRepository;
import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class WalletStatusService {

    private final Ledger ledger;
    private final UserService users;
    private final WalletStatusChangeRepository changes;

    public WalletStatusService(Ledger ledger, UserService users, WalletStatusChangeRepository changes) {
        this.ledger = ledger;
        this.users = users;
        this.changes = changes;
    }

    @Transactional
    public WalletStatusResponse freeze(UUID adminUserId, WalletStatusRequest request) {
        return change(adminUserId, request, true);
    }

    @Transactional
    public WalletStatusResponse unfreeze(UUID adminUserId, WalletStatusRequest request) {
        return change(adminUserId, request, false);
    }

    private WalletStatusResponse change(UUID adminUserId, WalletStatusRequest request, boolean freeze) {
        UUID walletId = ledger.walletOf(users.idOfPhone(request.phone()));
        boolean changed = freeze ? ledger.freeze(walletId) : ledger.unfreeze(walletId);
        String newStatus = freeze ? "FROZEN" : "ACTIVE";
        if (changed) {
            // Same transaction as the status change: both are saved, or neither is.
            changes.save(WalletStatusChange.of(walletId, adminUserId, newStatus, request.reason().strip()));
        }
        return new WalletStatusResponse(walletId, newStatus, changed);
    }
}