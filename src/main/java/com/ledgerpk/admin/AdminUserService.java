package com.ledgerpk.admin;

import com.ledgerpk.ledger.Ledger;
import com.ledgerpk.ledger.WalletSummary;
import com.ledgerpk.user.UserPage;
import com.ledgerpk.user.UserService;
import com.ledgerpk.user.UserSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AdminUserService {

    private final UserService users;
    private final Ledger ledger;

    public AdminUserService(UserService users, Ledger ledger) {
        this.users = users;
        this.ledger = ledger;
    }

    /** One page of users with their wallets: two queries in total, however many rows the page has. */
    @Transactional(readOnly = true)
    public AdminUsersPage list(String query, int page, int size) {
        UserPage found = users.search(query, page, size);
        Map<UUID, WalletSummary> wallets = ledger.walletsOf(found.items().stream().map(UserSummary::userId).toList());
        List<AdminUserRow> rows = found.items().stream()
                .map(user -> toRow(user, wallets.get(user.userId())))
                .toList();
        return new AdminUsersPage(rows, found.page(), found.size(), found.total());
    }

    private static AdminUserRow toRow(UserSummary user, WalletSummary wallet) {
        // Every user gets a wallet at signup, so a missing one would be a bug; show it as empty rather than fail the page.
        return wallet == null
                ? new AdminUserRow(user.userId(), user.phone(), user.fullName(), user.role(), null, 0, false)
                : new AdminUserRow(user.userId(), user.phone(), user.fullName(), user.role(),
                        wallet.walletId(), wallet.balance(), wallet.frozen());
    }
}
