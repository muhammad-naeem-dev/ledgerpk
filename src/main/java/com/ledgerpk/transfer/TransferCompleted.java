package com.ledgerpk.transfer;

import org.springframework.modulith.events.Externalized;

import java.util.UUID;

/**
 * Published when money has moved. Other modules react to it after the transfer commits,
 * and it is also sent to Kafka. The message key is the sender, so one user's transfers stay in order.
 */
@Externalized(TransferTopics.TRANSFERS + "::#{#this.senderUserId().toString()}")
public record TransferCompleted(UUID transferId, UUID senderUserId, UUID receiverUserId, long amount) {
}