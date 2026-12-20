package com.ledgerpk.transfer.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferReversalRepository extends JpaRepository<TransferReversal, UUID> {

    boolean existsByTransferId(UUID transferId);

    Optional<TransferReversal> findByTransferId(UUID transferId);

    List<TransferReversal> findByTransferIdIn(Collection<UUID> transferIds);
}
