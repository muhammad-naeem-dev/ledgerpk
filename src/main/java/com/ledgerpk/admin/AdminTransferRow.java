package com.ledgerpk.admin;

import com.ledgerpk.transfer.TransferDirection;
import com.ledgerpk.transfer.TransferStatus;

import java.time.Instant;
import java.util.UUID;

/** One transfer of the user the admin is looking at, seen from that user's side. Amount is in paisa. */
public record AdminTransferRow(UUID transferId, Instant createdAt, TransferDirection direction,
                               String counterpartyName, String counterpartyPhone, long amount,
                               TransferStatus status, String failureCode, boolean reversed) {
}
