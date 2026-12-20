package com.ledgerpk.ledger.internal;

import com.ledgerpk.ledger.Direction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** One balance the ledger tracks: a user's wallet or a platform account. */
@Entity
@Table(name = "accounts")
public class Account {

    @Id
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    private AccountKind kind;

    @Enumerated(EnumType.STRING)
    @Column(name = "normal_balance")
    private Direction normalBalance;

    @Column(name = "posted_debits")
    private long postedDebits;

    @Column(name = "posted_credits")
    private long postedCredits;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    protected Account() {
        // for JPA
    }

    public static Account newUserWallet(UUID userId) {
        Account account = new Account();
        account.id = UUID.randomUUID();
        account.userId = userId;
        account.kind = AccountKind.USER_WALLET;
        account.normalBalance = Direction.CREDIT;   // the platform owes this money to the user
        account.status = AccountStatus.ACTIVE;
        return account;
    }

    /** Balance in paisa, read from the side this account normally grows on. */
    public long balance() {
        return normalBalance == Direction.CREDIT
                ? postedCredits - postedDebits
                : postedDebits - postedCredits;
    }

    /** A user wallet may never go below zero. Platform accounts have no such limit. */
    public boolean canApply(long extraDebits, long extraCredits) {
        if (kind != AccountKind.USER_WALLET) {
            return true;
        }
        return Math.addExact(postedDebits, extraDebits) <= Math.addExact(postedCredits, extraCredits);
    }

    public void apply(Direction direction, long amount) {
        if (direction == Direction.DEBIT) {
            postedDebits = Math.addExact(postedDebits, amount);
        } else {
            postedCredits = Math.addExact(postedCredits, amount);
        }
    }

    public boolean isFrozen() {
        return status == AccountStatus.FROZEN;
    }


    /** Returns true if the status actually changed. */
    public boolean changeStatus(AccountStatus newStatus) {
        if (status == newStatus) {
            return false;
        }
        status = newStatus;
        return true;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getId() {
        return id;
    }
}