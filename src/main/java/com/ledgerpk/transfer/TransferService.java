package com.ledgerpk.transfer;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.ledger.Posting;
import com.ledgerpk.ledger.PostingResult;
import com.ledgerpk.security.RateLimits;
import com.ledgerpk.shared.IdempotencyKeyException;
import com.ledgerpk.transfer.internal.Transfer;
import com.ledgerpk.transfer.internal.TransferRepository;
import com.ledgerpk.transfer.internal.TransferReversal;
import com.ledgerpk.transfer.internal.TransferReversalRepository;
import com.ledgerpk.user.UserService;
import com.ledgerpk.user.UserSummary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TransferService {

    /** A day starts at midnight Pakistan time, as it does for the customer. */
    private static final ZoneId PAKISTAN = ZoneId.of("Asia/Karachi");

    private final TransferRepository transfers;
    private final TransferReversalRepository reversals;
    private final UserService users;
    private final Ledger ledger;
    private final ApplicationEventPublisher events;
    private final RateLimits rateLimits;
    private final JdbcClient jdbc;
    private final long dailyLimit;

    public TransferService(TransferRepository transfers, TransferReversalRepository reversals, UserService users,
                           Ledger ledger, ApplicationEventPublisher events, RateLimits rateLimits, JdbcClient jdbc,
                           @Value("${ledgerpk.transfer.daily-limit}") long dailyLimit) {
        this.transfers = transfers;
        this.reversals = reversals;
        this.users = users;
        this.ledger = ledger;
        this.events = events;
        this.rateLimits = rateLimits;
        this.jdbc = jdbc;
        this.dailyLimit = dailyLimit;
    }

    /**
     * Sends money from the sender's wallet to the wallet of toPhone.
     * The result of each Idempotency-Key is stored, so a retry always gets the same answer.
     */
    @Transactional
    public TransferResponse send(UUID senderUserId, String idempotencyKeyHeader, TransferRequest request) {
        UUID idempotencyKey = IdempotencyKeyException.parseUuid(idempotencyKeyHeader);
        String requestHash = hash(request);

        // 1. Same key again: return the stored result, whether it was posted or rejected.
        Optional<Transfer> previous = transfers.findBySenderUserIdAndIdempotencyKey(senderUserId, idempotencyKey);
        if (previous.isPresent()) {
            if (!previous.get().hasRequestHash(requestHash)) {
                throw IdempotencyKeyException.reused();
            }
            return toResponse(previous.get());
        }

        // 2. A retry above was free; a new transfer counts against the per-minute limit.
        rateLimits.checkTransfer(senderUserId);

        // 3. Checks that do not depend on balances. They fail before anything is stored.
        UUID fromWallet = ledger.walletOf(senderUserId);
        UUID receiverUserId = users.idOfPhone(request.toPhone());
        UUID toWallet = ledger.walletOf(receiverUserId);
        if (fromWallet.equals(toWallet)) {
            throw new CannotSendToSelfException();
        }

        // 4. Claim the key before moving money. Two copies at the same moment: the second waits, then fails (409).
        Transfer transfer = transfers.saveAndFlush(
                Transfer.pending(senderUserId, idempotencyKey, requestHash, fromWallet, toWallet, receiverUserId, request.amount()));

        // 5. The daily limit. A rejection is stored like any other, so a retry gets the same answer.
        if (wouldExceedDailyLimit(senderUserId, request.amount())) {
            transfer.markRejected("DAILY_LIMIT_EXCEEDED");
            return toResponse(transfer);
        }

        // 6. Move the money. The ledger locks both wallets, so parallel transfers cannot overdraw.
        PostingResult result = ledger.post(Posting.transfer(fromWallet, toWallet, request.amount(), "Transfer"));
        switch (result) {
            case PostingResult.Posted posted -> {
                transfer.markPosted(posted.transactionId());
                // Stored in the outbox in this same transaction; listeners run after the commit.
                events.publishEvent(new TransferCompleted(transfer.getId(), senderUserId, receiverUserId, request.amount()));
            }
            case PostingResult.Rejected rejected -> transfer.markRejected(rejected.reason().name());
        }
        return toResponse(transfer);
    }

    /** One transfer, for its sender or receiver. Anyone else gets 404, as if it did not exist (OWASP API1). */
    @Transactional(readOnly = true)
    public TransferDetails details(UUID userId, UUID transferId) {
        Transfer transfer = transfers.findById(transferId)
                .filter(t -> t.isVisibleTo(userId))
                .orElseThrow(TransferNotFoundException::new);
        boolean sent = transfer.getSenderUserId().equals(userId);
        UserSummary other = users.summaryOf(sent ? transfer.getReceiverUserId() : transfer.getSenderUserId());
        Instant reversedAt = reversals.findByTransferId(transferId).map(TransferReversal::getCreatedAt).orElse(null);
        return new TransferDetails(transfer.getId(), sent ? TransferDirection.SENT : TransferDirection.RECEIVED,
                transfer.getStatus(), transfer.getAmount(), other.fullName(), other.phone(), transfer.getCreatedAt(),
                transfer.getFailureCode(), reversedAt);
    }

    /** The latest 50 transfers a user sent or received, newest first. For the admin screen. */
    @Transactional(readOnly = true)
    public List<TransferSummary> recentOf(UUID userId) {
        List<Transfer> recent = transfers.findTop50BySenderUserIdOrReceiverUserIdOrderByCreatedAtDesc(userId, userId);
        if (recent.isEmpty()) {
            return List.of();
        }
        Set<UUID> reversed = reversals.findByTransferIdIn(recent.stream().map(Transfer::getId).toList()).stream()
                .map(TransferReversal::getTransferId)
                .collect(Collectors.toSet());
        return recent.stream()
                .map(t -> new TransferSummary(t.getId(), t.getSenderUserId(), t.getReceiverUserId(), t.getAmount(),
                        t.getStatus(), t.getFailureCode(), t.getCreatedAt(), reversed.contains(t.getId())))
                .toList();
    }

    /**
     * True if this amount would take the sender over the daily limit. A lock per sender, held until the
     * transaction ends, makes a second transfer wait here: two parallel transfers cannot both slip under it.
     */
    private boolean wouldExceedDailyLimit(UUID senderUserId, long amount) {
        long lockKey = senderUserId.getMostSignificantBits() ^ senderUserId.getLeastSignificantBits();
        jdbc.sql("SELECT pg_advisory_xact_lock(?)").param(lockKey).query((row, rowNumber) -> 1).list();
        Instant startOfToday = LocalDate.now(PAKISTAN).atStartOfDay(PAKISTAN).toInstant();
        return transfers.sumPostedSince(senderUserId, startOfToday) + amount > dailyLimit;
    }

    private static TransferResponse toResponse(Transfer transfer) {
        return new TransferResponse(transfer.getId(), transfer.getStatus(), transfer.getAmount(),
                transfer.getLedgerTransactionId(), transfer.getFailureCode());
    }

    /** A fingerprint of the request, so the same key cannot be reused for a different transfer. */
    private static String hash(TransferRequest request) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((request.toPhone() + "|" + request.amount()).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available in Java", e);
        }
    }
}