package com.ledgerpk.admin;

import com.ledgerpk.ledger.Reconciliation;
import com.ledgerpk.ledger.ReconciliationReport;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets an admin run the nightly books check on demand. */
@RestController
public class ReconciliationController {

    private final Reconciliation reconciliation;

    public ReconciliationController(Reconciliation reconciliation) {
        this.reconciliation = reconciliation;
    }

    @GetMapping("/api/v1/admin/reconciliation")
    public ReconciliationReport run() {
        return reconciliation.run();
    }
}