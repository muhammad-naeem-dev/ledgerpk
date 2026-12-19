package com.ledgerpk.admin.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "topups")
public class TopUp {

    @Id
    private UUID id;

    @Column(name = "admin_user_id")
    private UUID adminUserId;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "wallet_id")
    private UUID walletId;

    private long amount;

    @Column(name = "ledger_transaction_id")
    private UUID ledgerTransactionId;

    protected TopUp() {
        // for JPA
    }

    public static TopUp claim(UUID adminUserId, String idempotencyKey, UUID walletId, long amount) {
        TopUp topUp = new TopUp();
        topUp.id = UUID.randomUUID();
        topUp.adminUserId = adminUserId;
        topUp.idempotencyKey = idempotencyKey;
        topUp.walletId = walletId;
        topUp.amount = amount;
        return topUp;
    }

    public void recordPosting(UUID ledgerTransactionId) {
        this.ledgerTransactionId = ledgerTransactionId;
    }

    public boolean isSameRequest(UUID walletId, long amount) {
        return this.walletId.equals(walletId) && this.amount == amount;
    }

    public UUID getId() {
        return id;
    }

    public UUID getWalletId() {
        return walletId;
    }

    public long getAmount() {
        return amount;
    }

    public UUID getLedgerTransactionId() {
        return ledgerTransactionId;
    }
}