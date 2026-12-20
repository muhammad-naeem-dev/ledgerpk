package com.ledgerpk.transfer.internal;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {

    Optional<Transfer> findBySenderUserIdAndIdempotencyKey(UUID senderUserId, UUID idempotencyKey);

    /** SELECT ... FOR UPDATE on one transfer. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transfer t where t.id = :id")
    Optional<Transfer> findByIdForUpdate(@Param("id") UUID id);

    /** Money a user sent since a moment, counting only transfers that moved money. */
    @Query(value = """
            SELECT CAST(COALESCE(SUM(amount), 0) AS BIGINT) FROM transfers
            WHERE sender_user_id = :sender AND status = 'POSTED' AND created_at >= :since
            """, nativeQuery = true)
    long sumPostedSince(@Param("sender") UUID senderUserId, @Param("since") Instant since);

    List<Transfer> findTop50BySenderUserIdOrReceiverUserIdOrderByCreatedAtDesc(UUID senderUserId, UUID receiverUserId);
}
