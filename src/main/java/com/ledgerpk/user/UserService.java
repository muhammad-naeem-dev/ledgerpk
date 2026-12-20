package com.ledgerpk.user;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.security.AccessToken;
import com.ledgerpk.security.RateLimits;
import com.ledgerpk.security.TokenService;
import com.ledgerpk.shared.PhoneMask;
import com.ledgerpk.user.internal.User;
import com.ledgerpk.user.internal.UserRepository;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final EntityManager entityManager;
    private final Ledger ledger;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final RateLimits rateLimits;
    private final String dummyHash;

    public UserService(UserRepository users, EntityManager entityManager, Ledger ledger,
                       PasswordEncoder passwordEncoder, TokenService tokens, RateLimits rateLimits) {
        this.users = users;
        this.entityManager = entityManager;
        this.ledger = ledger;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.rateLimits = rateLimits;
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
        rateLimits.checkLoginAllowed(request.phone());
        User user = users.findByPhone(request.phone()).orElse(null);
        // Check a hash even when the phone is unknown, so the response time does not reveal which phones exist.
        String hash = (user != null) ? user.getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !passwordMatches) {
            rateLimits.recordLoginFailure(request.phone());
            log.warn("Failed login for {}", PhoneMask.mask(request.phone()));
            throw new InvalidCredentialsException();
        }
        rateLimits.clearLoginFailures(request.phone());
        AccessToken token = tokens.issue(user.getId(), user.getRole().name());
        return new LoginResponse(token.value(), "Bearer", token.expiresInSeconds());
    }

    @Transactional(readOnly = true)
    public MeResponse profile(UUID userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User not found: " + userId));
        UUID walletId = ledger.walletOf(userId);
        return new MeResponse(user.getId(), user.getPhone(), user.getFullName(), walletId, ledger.balanceOf(walletId),
                user.getRole().name());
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

    /**
     * Users whose phone or name contains the query, sorted by name, one page at a time. For the admin screen.
     * A phone typed the local way (0300...) also matches the stored +92300... form.
     */
    @Transactional(readOnly = true)
    public UserPage search(String query, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("fullName"));
        String text = query == null ? "" : query.strip();
        Page<User> found;
        if (text.isEmpty()) {
            found = users.findAll(pageable);
        } else {
            String phonePart = text.startsWith("0") ? text.substring(1) : text;
            found = users.findByPhoneContainingOrFullNameContainingIgnoreCase(phonePart, text, pageable);
        }
        return new UserPage(
                found.map(user -> new UserSummary(user.getId(), user.getPhone(), user.getFullName(), user.getRole().name()))
                        .getContent(),
                found.getNumber(), found.getSize(), found.getTotalElements());
    }
}
