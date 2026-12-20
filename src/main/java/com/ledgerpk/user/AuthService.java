package com.ledgerpk.user;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.security.AccessToken;
import com.ledgerpk.security.RateLimits;
import com.ledgerpk.security.TokenService;
import com.ledgerpk.shared.PhoneMask;
import com.ledgerpk.user.internal.OneTimeCodes;
import com.ledgerpk.user.internal.OtpChallenge;
import com.ledgerpk.user.internal.OtpPurpose;
import com.ledgerpk.user.internal.PasswordPolicy;
import com.ledgerpk.user.internal.User;
import com.ledgerpk.user.internal.UserRepository;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Signup, login and passwords. Signup and login have two steps: first the details or the password, then a
 * one-time code sent by SMS, which proves the user holds the phone.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final EntityManager entityManager;
    private final Ledger ledger;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final OneTimeCodes codes;
    private final TokenService tokens;
    private final RateLimits rateLimits;
    private final String dummyHash;

    public AuthService(UserRepository users, EntityManager entityManager, Ledger ledger, PasswordEncoder passwordEncoder,
                       PasswordPolicy passwordPolicy, OneTimeCodes codes, TokenService tokens, RateLimits rateLimits) {
        this.users = users;
        this.entityManager = entityManager;
        this.ledger = ledger;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.codes = codes;
        this.tokens = tokens;
        this.rateLimits = rateLimits;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");
    }

    /** Signup step 1: checks the details and sends a code. Nothing is created yet. */
    public OtpSentResponse startSignup(SignupRequest request) {
        if (users.existsByPhone(request.phone())) {
            throw new PhoneAlreadyRegisteredException();
        }
        passwordPolicy.check(request.password(), request.phone());
        return codes.startSignup(request.phone(), request.fullName().strip(), passwordEncoder.encode(request.password()));
    }

    /** Signup step 2: the right code creates the user and an empty wallet in one transaction, then logs them in. */
    @Transactional
    public LoginResponse finishSignup(VerifyCodeRequest request) {
        OtpChallenge challenge = codes.verify(request.challengeId(), OtpPurpose.SIGNUP, request.code());
        if (users.existsByPhone(challenge.getPhone())) {
            throw new PhoneAlreadyRegisteredException();   // another signup for this phone finished first
        }
        User user = User.create(challenge.getPhone(), challenge.getPendingFullName(), challenge.getPendingPasswordHash());
        entityManager.persist(user);
        ledger.openUserWallet(user.getId());
        return tokenFor(user);
    }

    /** Login step 1: checks the password, then sends a code. */
    public OtpSentResponse startLogin(LoginRequest request) {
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
        return codes.start(OtpPurpose.LOGIN, user.getId(), user.getPhone());
    }

    /** Login step 2: the right code returns the access token. */
    public LoginResponse finishLogin(VerifyCodeRequest request) {
        OtpChallenge challenge = codes.verify(request.challengeId(), OtpPurpose.LOGIN, request.code());
        return tokenFor(userById(challenge.getUserId()));
    }

    public OtpSentResponse resendCode(ResendCodeRequest request) {
        return codes.resend(request.challengeId());
    }

    /** Sends a reset code. A phone with no account gets the same answer, so this does not reveal who has one. */
    public OtpSentResponse forgotPassword(ForgotPasswordRequest request) {
        return users.findByPhone(request.phone())
                .map(user -> codes.start(OtpPurpose.RESET_PASSWORD, user.getId(), user.getPhone()))
                .orElseGet(() -> codes.pretend(request.phone()));
    }

    /** Sets a new password with a reset code. The password is checked first, so a weak one does not use up the code. */
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String phone = codes.phoneOf(request.challengeId(), OtpPurpose.RESET_PASSWORD);
        passwordPolicy.check(request.newPassword(), phone);
        OtpChallenge challenge = codes.verify(request.challengeId(), OtpPurpose.RESET_PASSWORD, request.code());
        userById(challenge.getUserId()).changePasswordHash(passwordEncoder.encode(request.newPassword()));
        rateLimits.clearLoginFailures(phone);
        log.info("Password reset for {}", PhoneMask.mask(phone));
    }

    /** A logged-in user changes their password. Wrong current passwords count like wrong logins. */
    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userById(userId);
        rateLimits.checkLoginAllowed(user.getPhone());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            rateLimits.recordLoginFailure(user.getPhone());
            throw new WrongPasswordException();
        }
        passwordPolicy.check(request.newPassword(), user.getPhone());
        user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
        log.info("Password changed for {}", PhoneMask.mask(user.getPhone()));
    }

    private User userById(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new IllegalStateException("User not found: " + userId));
    }

    private LoginResponse tokenFor(User user) {
        AccessToken token = tokens.issue(user.getId(), user.getRole().name());
        return new LoginResponse(token.value(), "Bearer", token.expiresInSeconds());
    }
}
