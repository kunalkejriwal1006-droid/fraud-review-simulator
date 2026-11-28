package com.fraudreview.simulator;

import java.util.List;

/**
 * Independent review rule. Implementations must be safe to run in parallel
 * with other rules (no shared mutable state across rule instances).
 */
public interface Rule {

    /** Stable reason code written to the audit CSV (e.g. {@code HIGH_AMOUNT}). */
    String reasonCode();

    /**
     * Evaluate the full transaction list and return every transaction this rule flags.
     * Rules that depend on order should sort a local copy themselves.
     */
    List<Transaction> apply(List<Transaction> transactions);
}
