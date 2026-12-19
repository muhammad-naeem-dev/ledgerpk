package com.ledgerpk.admin.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TopUpRepository extends JpaRepository<TopUp, UUID> {

    Optional<TopUp> findByAdminUserIdAndIdempotencyKey(UUID adminUserId, String idempotencyKey);
}