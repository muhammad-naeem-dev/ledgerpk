package com.ledgerpk.ledger;

import com.ledgerpk.ledger.internal.Account;
import com.ledgerpk.ledger.internal.AccountKind;
import com.ledgerpk.ledger.internal.AccountRepository;
import com.ledgerpk.ledger.internal.AccountStatus;
import com.ledgerpk.ledger.internal.LedgerEntry;
import com.ledgerpk.ledger.internal.LedgerTransaction;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

/**
 * The only way money changes in LedgerPK.
 * Every posting is balanced, written once, never changed, and applied all-or-nothing.
 */
@Service
public class Ledger {

    private final AccountRepository accounts;
    private final EntityManager entityManager;

    public Ledger(AccountRepository accounts, EntityManager entityManager) {
        this.accounts = accounts;
        this.entityManager = entityManager;
    }

    /** Creates an empty wallet for a user and returns its account id. */
    @Transactional
    public UUID openUserWallet(UUID userId) {
        Account wallet = Account.newUserWallet(userId);
        entityManager.persist(wallet);
        return wallet.getId();
    }

    /** The current balance of an account, in paisa. */
    @Transactional(readOnly = true)
    public long balanceOf(UUID accountId) {
        return accounts.findById(accountId)
                .map(Account::balance)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountId));
    }

    /** The wallet account id of a user. */
    @Transactional(readOnly = true)
    public UUID walletOf(UUID userId) {
        return accounts.findWalletOf(userId)
                .map(Account::getId)
                .orElseThrow(() -> new IllegalArgumentException("No wallet for user: " + userId));
    }

    /** Wallet id, balance and status for many users at once, in one query. Keyed by user id. */
    @Transactional(readOnly = true)
    public Map<UUID, WalletSummary> walletsOf(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, WalletSummary> wallets = new HashMap<>();
        for (Account wallet : accounts.findByUserIdInAndKind(userIds, AccountKind.USER_WALLET)) {
            wallets.put(wallet.getUserId(), new WalletSummary(wallet.getId(), wallet.balance(), wallet.isFrozen()));
        }
        return wallets;
    }

    /** Freezes an account: no money can go out or come in. Returns false if it was already frozen. */
    @Transactional
    public boolean freeze(UUID accountId) {
        return lockExisting(accountId).changeStatus(AccountStatus.FROZEN);
    }

    /** Makes a frozen account usable again. Returns false if it was already active. */
    @Transactional
    public boolean unfreeze(UUID accountId) {
        return lockExisting(accountId).changeStatus(AccountStatus.ACTIVE);
    }

    @Transactional
    public PostingResult post(Posting posting) {
        return post(posting, false);
    }

    /**
     * An admin correction, such as a reversal. It may move money in a frozen wallet: freezing stops the
     * user, not the support team. Every other rule still holds, so a wallet still cannot go below zero.
     */
    @Transactional
    public PostingResult postCorrection(Posting posting) {
        return post(posting, true);
    }

    private PostingResult post(Posting posting, boolean allowFrozen) {
        // 1. Lock every account in the same order (sorted by id), so two postings never deadlock.
        Map<UUID, Account> locked = new HashMap<>();
        for (UUID id : new TreeSet<>(posting.lines().stream().map(Posting.Line::accountId).toList())) {
            Optional<Account> account = lock(id);
            if (account.isEmpty()) {
                return new PostingResult.Rejected(PostingResult.Reason.ACCOUNT_NOT_FOUND);
            }
            locked.put(id, account.get());
        }

        // 2. Business checks. Nothing has been written yet, so a rejection changes nothing.
        for (Account account : locked.values()) {
            if (account.isFrozen() && !allowFrozen) {
                return new PostingResult.Rejected(PostingResult.Reason.ACCOUNT_FROZEN);
            }
            long debits = sum(posting, account.getId(), Direction.DEBIT);
            long credits = sum(posting, account.getId(), Direction.CREDIT);
            if (!account.canApply(debits, credits)) {
                return new PostingResult.Rejected(PostingResult.Reason.INSUFFICIENT_FUNDS);
            }
        }

        // 3. Write the transaction, its entries, and the new account counters.
        LedgerTransaction transaction = new LedgerTransaction(UUID.randomUUID(), posting.description());
        entityManager.persist(transaction);
        entityManager.flush();   // the transaction row must exist before its entries point to it
        for (Posting.Line line : posting.lines()) {
            entityManager.persist(new LedgerEntry(transaction.getId(), line.accountId(), line.direction(), line.amount()));
            locked.get(line.accountId()).apply(line.direction(), line.amount());
        }
        return new PostingResult.Posted(transaction.getId());
    }

    /** SELECT ... FOR UPDATE, then a fresh read. Waits while another transaction holds the lock. */
    private Optional<Account> lock(UUID accountId) {
        Optional<Account> account = accounts.findByIdForUpdate(accountId);
        // If this transaction loaded the account earlier (e.g. walletOf), JPA hands back that old copy
        // and ignores the fresh row. Now that we hold the lock, read the latest committed numbers.
        if (account.isPresent()) {
            entityManager.refresh(account.get());
        }
        return account;
    }

    private Account lockExisting(UUID accountId) {
        return lock(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountId));
    }

    private static long sum(Posting posting, UUID accountId, Direction direction) {
        long total = 0;
        for (Posting.Line line : posting.lines()) {
            if (line.accountId().equals(accountId) && line.direction() == direction) {
                total = Math.addExact(total, line.amount());
            }
        }
        return total;
    }
}