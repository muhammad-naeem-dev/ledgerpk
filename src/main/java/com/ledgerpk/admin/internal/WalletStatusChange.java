package com.ledgerpk.admin.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** One freeze or unfreeze, kept for audit. Never updated or deleted. */
@Entity
@Table(name = "wallet_status_changes")
public class WalletStatusChange {

    @Id
    private UUID id;

    @Column(name = "wallet_id")
    private UUID walletId;

    @Column(name = "admin_user_id")
    private UUID adminUserId;

    @Column(name = "new_status")
    private String newStatus;

    private String reason;

    protected WalletStatusChange() {
        // for JPA
    }

    public static WalletStatusChange of(UUID walletId, UUID adminUserId, String newStatus, String reason) {
        WalletStatusChange change = new WalletStatusChange();
        change.id = UUID.randomUUID();
        change.walletId = walletId;
        change.adminUserId = adminUserId;
        change.newStatus = newStatus;
        change.reason = reason;
        return change;
    }
}