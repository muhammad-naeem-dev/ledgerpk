package com.ledgerpk.user;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.ledger.WalletSummary;
import com.ledgerpk.user.internal.User;
import com.ledgerpk.user.internal.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository users;
    private final Ledger ledger;

    public UserService(UserRepository users, Ledger ledger) {
        this.users = users;
        this.ledger = ledger;
    }

    @Transactional(readOnly = true)
    public MeResponse profile(UUID userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User not found: " + userId));
        WalletSummary wallet = ledger.walletsOf(List.of(userId)).get(userId);
        if (wallet == null) {
            throw new IllegalStateException("No wallet for user: " + userId);
        }
        return new MeResponse(user.getId(), user.getPhone(), user.getFullName(), wallet.walletId(), wallet.balance(),
                user.getRole().name(), wallet.frozen());
    }

    /** Phone and name of one user. */
    @Transactional(readOnly = true)
    public UserSummary summaryOf(UUID userId) {
        return users.findById(userId)
                .map(UserService::toSummary)
                .orElseThrow(() -> new IllegalStateException("User not found: " + userId));
    }

    /** Phone and name of many users in one query, keyed by user id. */
    @Transactional(readOnly = true)
    public Map<UUID, UserSummary> summariesOf(Collection<UUID> userIds) {
        return users.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, UserService::toSummary));
    }

    private static UserSummary toSummary(User user) {
        return new UserSummary(user.getId(), user.getPhone(), user.getFullName(), user.getRole().name());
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
