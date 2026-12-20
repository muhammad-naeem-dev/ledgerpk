package com.ledgerpk.admin;

import com.ledgerpk.admin.internal.TopUp;
import com.ledgerpk.admin.internal.TopUpRepository;
import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.ledger.Posting;
import com.ledgerpk.ledger.PostingResult;
import com.ledgerpk.ledger.SystemAccounts;
import com.ledgerpk.shared.IdempotencyKeyException;
import com.ledgerpk.user.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class TopUpService {

    private final TopUpRepository topUps;
    private final UserService users;
    private final Ledger ledger;
    private final ApplicationEventPublisher events;

    public TopUpService(TopUpRepository topUps, UserService users, Ledger ledger, ApplicationEventPublisher events) {
        this.topUps = topUps;
        this.users = users;
        this.ledger = ledger;
        this.events = events;
    }

    /**
     * Adds mock money to a user's wallet: the system cash account is debited, the wallet is credited.
     * Safe to retry: the same Idempotency-Key never adds money twice.
     */
    @Transactional
    public TopUpResponse topUp(UUID adminUserId, String idempotencyKey, TopUpRequest request) {
        IdempotencyKeyException.check(idempotencyKey);
        UUID userId = users.idOfPhone(request.phone());
        UUID walletId = ledger.walletOf(userId);

        // 1. A retry of a request we already handled gets the same answer, and no new money.
        Optional<TopUp> previous = topUps.findByAdminUserIdAndIdempotencyKey(adminUserId, idempotencyKey);
        if (previous.isPresent()) {
            if (!previous.get().isSameRequest(walletId, request.amount())) {
                throw IdempotencyKeyException.reused();
            }
            return toResponse(previous.get());
        }

        // 2. Claim the key before moving money. If two copies arrive at the same moment,
        //    the second waits on the unique key, then fails, and its whole transaction rolls back (409).
        TopUp topUp = topUps.saveAndFlush(TopUp.claim(adminUserId, idempotencyKey, walletId, request.amount()));

        // 3. Move the money. A rejection throws, which also rolls back the claim from step 2.
        PostingResult result = ledger.post(Posting.transfer(SystemAccounts.CASH, walletId, request.amount(), "Top-up"));
        switch (result) {
            case PostingResult.Posted posted -> {
                topUp.recordPosting(posted.transactionId());
                events.publishEvent(new TopUpCompleted(topUp.getId(), userId, request.amount()));
            }
            case PostingResult.Rejected rejected -> throw new TopUpRejectedException(rejected.reason());
        }
        return toResponse(topUp);
    }

    private static TopUpResponse toResponse(TopUp topUp) {
        return new TopUpResponse(topUp.getId(), topUp.getLedgerTransactionId(), topUp.getWalletId(), topUp.getAmount());
    }
}