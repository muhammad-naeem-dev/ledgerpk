package com.ledgerpk.transfer.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Audit record of an admin reversal: which transfer, who, why, and the ledger transaction that moved the money back. */
@Entity
@Table(name = "transfer_reversals")
public class TransferReversal {

    @Id
    private UUID id;

    @Column(name = "transfer_id")
    private UUID transferId;

    @Column(name = "admin_user_id")
    private UUID adminUserId;

    private String reason;

    @Column(name = "ledger_transaction_id")
    private UUID ledgerTransactionId;

    @Column(name = "created_at")
    private Instant createdAt;

    protected TransferReversal() {
        // for JPA
    }

    public static TransferReversal of(UUID transferId, UUID adminUserId, String reason, UUID ledgerTransactionId) {
        TransferReversal reversal = new TransferReversal();
        reversal.id = UUID.randomUUID();
        reversal.transferId = transferId;
        reversal.adminUserId = adminUserId;
        reversal.reason = reason;
        reversal.ledgerTransactionId = ledgerTransactionId;
        reversal.createdAt = Instant.now();
        return reversal;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTransferId() {
        return transferId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
