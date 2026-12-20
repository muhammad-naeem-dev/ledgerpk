package com.ledgerpk.ledger;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The result of checking the books. ok is true only when nothing is wrong. */
public record ReconciliationReport(boolean ok, Instant checkedAt, int accountsChecked,
                                   List<AccountMismatch> accountMismatches,
                                   List<UUID> unbalancedTransactions) {

    /** An account whose counters disagree with the sum of its entries. */
    public record AccountMismatch(UUID accountId, long postedDebits, long postedCredits,
                                  long entryDebits, long entryCredits) {
    }
}