package com.ledgerpk.transfer;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.ledger.Posting;
import com.ledgerpk.ledger.PostingResult;
import com.ledgerpk.transfer.internal.Transfer;
import com.ledgerpk.transfer.internal.TransferRepository;
import com.ledgerpk.transfer.internal.TransferReversal;
import com.ledgerpk.transfer.internal.TransferReversalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ReversalService {

    private static final Logger log = LoggerFactory.getLogger(ReversalService.class);

    private final TransferRepository transfers;
    private final TransferReversalRepository reversals;
    private final Ledger ledger;
    private final ApplicationEventPublisher events;

    public ReversalService(TransferRepository transfers, TransferReversalRepository reversals, Ledger ledger,
                           ApplicationEventPublisher events) {
        this.transfers = transfers;
        this.reversals = reversals;
        this.ledger = ledger;
        this.events = events;
    }

    /**
     * Sends the money of a posted transfer back to its sender, as a new posting in the opposite direction.
     * The original transfer stays in the ledger untouched: entries are only ever added, never changed.
     */
    @Transactional
    public ReversalResponse reverse(UUID transferId, UUID adminUserId, String reason) {
        // Lock the transfer, so two admins reversing it at the same moment cannot both succeed.
        Transfer transfer = transfers.findByIdForUpdate(transferId).orElseThrow(TransferNotFoundException::new);
        if (transfer.getStatus() != TransferStatus.POSTED) {
            throw ReversalRejectedException.notReversible();
        }
        if (reversals.existsByTransferId(transferId)) {
            throw ReversalRejectedException.alreadyReversed();
        }
        Posting moneyBack = Posting.transfer(transfer.getToAccountId(), transfer.getFromAccountId(),
                transfer.getAmount(), "Reversal");
        return switch (ledger.postCorrection(moneyBack)) {
            case PostingResult.Posted posted -> {
                TransferReversal reversal = reversals.save(
                        TransferReversal.of(transferId, adminUserId, reason.strip(), posted.transactionId()));
                events.publishEvent(new TransferReversed(reversal.getId(), transferId, transfer.getSenderUserId(),
                        transfer.getReceiverUserId(), transfer.getAmount()));
                log.info("Transfer {} reversed by admin {}", transferId, adminUserId);
                yield new ReversalResponse(reversal.getId(), transferId, transfer.getAmount(), posted.transactionId());
            }
            case PostingResult.Rejected rejected -> throw ReversalRejectedException.couldNotMove(rejected.reason().name());
        };
    }
}
