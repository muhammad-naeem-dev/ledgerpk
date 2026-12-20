package com.ledgerpk.user.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    boolean existsByPhone(String phone);

    Optional<User> findByPhone(String phone);

    Page<User> findByPhoneContainingOrFullNameContainingIgnoreCase(String phone, String fullName, Pageable pageable);
}