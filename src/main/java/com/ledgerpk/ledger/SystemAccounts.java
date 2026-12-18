package com.ledgerpk.ledger;

import java.util.UUID;

/** Accounts that belong to the platform, not to a user. */
public final class SystemAccounts {

    /** Platform cash, created by V1__init.sql. Top-ups are debited from here. */
    public static final UUID CASH = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private SystemAccounts() {
    }
}