package com.ledgerpk.user;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.security.AccessToken;
import com.ledgerpk.security.TokenService;
import com.ledgerpk.user.internal.User;
import com.ledgerpk.user.internal.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository users;
    private final EntityManager entityManager;
    private final Ledger ledger;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final String dummyHash;

    public UserService(UserRepository users, EntityManager entityManager, Ledger ledger,
                       PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.entityManager = entityManager;
        this.ledger = ledger;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");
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

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = users.findByPhone(request.phone()).orElse(null);
        // Check a hash even when the phone is unknown, so the response time does not reveal which phones exist.
        String hash = (user != null) ? user.getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        AccessToken token = tokens.issue(user.getId(), user.getRole().name());
        return new LoginResponse(token.value(), "Bearer", token.expiresInSeconds());
    }

    @Transactional(readOnly = true)
    public MeResponse profile(UUID userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User not found: " + userId));
        UUID walletId = ledger.walletOf(userId);
        return new MeResponse(user.getId(), user.getPhone(), user.getFullName(), walletId, ledger.balanceOf(walletId));
    }

    /** The id of the user with this phone number. */
    @Transactional(readOnly = true)
    public UUID idOfPhone(String phone) {
        return users.findByPhone(phone)
                .map(User::getId)
                .orElseThrow(UserNotFoundException::new);
    }


    /** The full name of a user, e.g. for notifications. */
    @Transactional(readOnly = true)
    public String fullNameOf(UUID userId) {
        return users.findById(userId)
                .map(User::getFullName)
                .orElseThrow(() -> new IllegalStateException("User not found: " + userId));
    }


    /** Name and phone of a registered user, shown to a sender before they confirm a payment. */
    @Transactional(readOnly = true)
    public RecipientResponse recipientByPhone(String phone) {
        return users.findByPhone(phone)
                .map(user -> new RecipientResponse(user.getPhone(), user.getFullName()))
                .orElseThrow(UserNotFoundException::new);
    }
}