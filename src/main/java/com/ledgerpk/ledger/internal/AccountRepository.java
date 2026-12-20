package com.ledgerpk.ledger.internal;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    /** SELECT ... FOR UPDATE: other transactions wait until ours commits. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") UUID id);

    Optional<Account> findByUserIdAndKind(UUID userId, AccountKind kind);

    /** A user's wallet. The V2 migration makes sure there is at most one. */
    default Optional<Account> findWalletOf(UUID userId) {
        return findByUserIdAndKind(userId, AccountKind.USER_WALLET);
    }

    List<Account> findByUserIdInAndKind(Collection<UUID> userIds, AccountKind kind);
}
