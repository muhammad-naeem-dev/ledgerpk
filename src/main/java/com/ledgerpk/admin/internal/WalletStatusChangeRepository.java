package com.ledgerpk.admin.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WalletStatusChangeRepository extends JpaRepository<WalletStatusChange, UUID> {
}