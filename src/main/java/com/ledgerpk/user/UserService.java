package com.ledgerpk.user;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.user.internal.User;
import com.ledgerpk.user.internal.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository users;
    private final EntityManager entityManager;
    private final Ledger ledger;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserRepository users, EntityManager entityManager, Ledger ledger) {
        this.users = users;
        this.entityManager = entityManager;
        this.ledger = ledger;
    }

    /** Creates the user and an empty wallet in one transaction: both exist, or neither does. */
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (users.existsByPhone(request.phone())) {
            throw new PhoneAlreadyRegisteredException();
        }
        User user = User.create(request.phone(), request.fullName().strip(), passwordEncoder.encode(request.password()));
        entityManager.persist(user);
        UUID walletId = ledger.openUserWallet(user.getId());
        return new SignupResponse(user.getId(), walletId);
    }
}