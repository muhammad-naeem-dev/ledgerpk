package com.ledgerpk.ledger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReconciliationJob {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationJob.class);

    private final Reconciliation reconciliation;

    public ReconciliationJob(Reconciliation reconciliation) {
        this.reconciliation = reconciliation;
    }

    /** Every night at 02:00 Pakistan time. In a real company a failure here would alert the on-call engineer. */
    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Karachi")
    public void runNightly() {
        ReconciliationReport report = reconciliation.run();
        if (report.ok()) {
            log.info("Reconciliation OK: {} accounts checked", report.accountsChecked());
        } else {
            log.error("Reconciliation FAILED: {} account mismatches, {} unbalanced transactions. Details: {}",
                    report.accountMismatches().size(), report.unbalancedTransactions().size(), report);
        }
    }
}