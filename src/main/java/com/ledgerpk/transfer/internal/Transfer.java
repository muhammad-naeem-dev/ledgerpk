package com.ledgerpk.transfer.internal;

import com.ledgerpk.transfer.TransferStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transfers")
public class Transfer {

    @Id
    private UUID id;

    @Column(name = "sender_user_id")
    private UUID senderUserId;

    @Column(name = "receiver_user_id")
    private UUID receiverUserId;

    @Column(name = "idempotency_key")
    private UUID idempotencyKey;

    @JdbcTypeCode(SqlTypes.CHAR)   // the column is CHAR(64), not VARCHAR
    @Column(name = "request_hash")
    private String requestHash;

    @Column(name = "from_account_id")
    private UUID fromAccountId;

    @Column(name = "to_account_id")
    private UUID toAccountId;

    private long amount;

    @Enumerated(EnumType.STRING)
    private TransferStatus status;

    @Column(name = "failure_code")
    private String failureCode;

    @Column(name = "ledger_transaction_id")
    private UUID ledgerTransactionId;

    @Column(name = "created_at")
    private Instant createdAt;

    protected Transfer() {
        // for JPA
    }

    public static Transfer pending(UUID senderUserId, UUID idempotencyKey, String requestHash,
                                   UUID fromAccountId, UUID toAccountId, UUID receiverUserId, long amount) {
        Transfer transfer = new Transfer();
        transfer.id = UUID.randomUUID();
        transfer.senderUserId = senderUserId;
        transfer.receiverUserId = receiverUserId;
        transfer.idempotencyKey = idempotencyKey;
        transfer.requestHash = requestHash;
        transfer.fromAccountId = fromAccountId;
        transfer.toAccountId = toAccountId;
        transfer.amount = amount;
        transfer.status = TransferStatus.PENDING;
        transfer.createdAt = Instant.now();
        return transfer;
    }

    public void markPosted(UUID ledgerTransactionId) {
        this.status = TransferStatus.POSTED;
        this.ledgerTransactionId = ledgerTransactionId;
    }

    public void markRejected(String failureCode) {
        this.status = TransferStatus.REJECTED;
        this.failureCode = failureCode;
    }

    public boolean hasRequestHash(String hash) {
        return requestHash.equals(hash);
    }

    /** The sender sees every transfer; the receiver only one that moved money. */
    public boolean isVisibleTo(UUID userId) {
        return senderUserId.equals(userId) || (receiverUserId.equals(userId) && status == TransferStatus.POSTED);
    }

    public UUID getSenderUserId() {
        return senderUserId;
    }

    public UUID getReceiverUserId() {
        return receiverUserId;
    }

    public UUID getFromAccountId() {
        return fromAccountId;
    }

    public UUID getToAccountId() {
        return toAccountId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getId() {
        return id;
    }

    public long getAmount() {
        return amount;
    }

    public TransferStatus getStatus() {
        return status;
    }

    public String getFailureCode() {
        return failureCode;
    }

    public UUID getLedgerTransactionId() {
        return ledgerTransactionId;
    }
}