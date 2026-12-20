package com.ledgerpk.transfer;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.ledger.Posting;
import com.ledgerpk.ledger.PostingResult;
import com.ledgerpk.security.RateLimits;
import com.ledgerpk.shared.IdempotencyKeyException;
import com.ledgerpk.transfer.internal.Transfer;
import com.ledgerpk.transfer.internal.TransferRepository;
import com.ledgerpk.user.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private final TransferRepository transfers;
    private final UserService users;
    private final Ledger ledger;
    private final ApplicationEventPublisher events;
    private final RateLimits rateLimits;

    public TransferService(TransferRepository transfers, UserService users, Ledger ledger,
                           ApplicationEventPublisher events, RateLimits rateLimits) {
        this.transfers = transfers;
        this.users = users;
        this.ledger = ledger;
        this.events = events;
        this.rateLimits = rateLimits;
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
                Transfer.pending(senderUserId, idempotencyKey, requestHash, fromWallet, toWallet, request.amount()));

        // 5. Move the money. The ledger locks both wallets, so parallel transfers cannot overdraw.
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