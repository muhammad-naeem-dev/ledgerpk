package com.ledgerpk.user;

import com.ledgerpk.ledger.Direction;
import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.ledger.LedgerEntryView;
import com.ledgerpk.ledger.LedgerHistory;
import com.ledgerpk.user.internal.User;
import com.ledgerpk.user.internal.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HistoryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final Ledger ledger;
    private final LedgerHistory ledgerHistory;
    private final UserRepository users;

    public HistoryService(Ledger ledger, LedgerHistory ledgerHistory, UserRepository users) {
        this.ledger = ledger;
        this.ledgerHistory = ledgerHistory;
        this.users = users;
    }

    /** The user's passbook, newest first, one page at a time. */
    @Transactional(readOnly = true)
    public HistoryPage history(UUID userId, Long cursor, int limit) {
        int pageSize = Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
        UUID walletId = ledger.walletOf(userId);

        // Ask for one extra row: if it comes back, there is a next page.
        List<LedgerEntryView> rows = ledgerHistory.entriesOf(walletId, cursor, pageSize + 1);
        boolean hasNextPage = rows.size() > pageSize;
        List<LedgerEntryView> page = hasNextPage ? rows.subList(0, pageSize) : rows;

        // Load every counterparty in one query, not one query per row (the "N+1" problem).
        Set<UUID> counterpartyIds = page.stream()
                .map(LedgerEntryView::counterpartyUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, User> counterparties = users.findAllById(counterpartyIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<HistoryItem> items = page.stream()
                .map(entry -> toItem(entry, counterparties.get(entry.counterpartyUserId())))
                .toList();
        Long nextCursor = hasNextPage ? page.getLast().entryId() : null;
        return new HistoryPage(items, nextCursor);
    }

    private static HistoryItem toItem(LedgerEntryView entry, User counterparty) {
        return new HistoryItem(
                entry.entryId(),
                entry.transactionId(),
                entry.direction() == Direction.CREDIT ? "IN" : "OUT",   // a credit to a wallet is money coming in
                entry.amount(),
                entry.description(),
                counterparty != null ? counterparty.getFullName() : "LedgerPK",   // no user: the system cash account
                counterparty != null ? counterparty.getPhone() : null,
                entry.createdAt());
    }
}