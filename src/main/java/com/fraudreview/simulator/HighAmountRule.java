package com.fraudreview.simulator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Flags unusually large charges so a human can confirm they are legitimate.
 * Independent of other transactions (no ordering required).
 */
public final class HighAmountRule implements Rule {

    public static final String REASON_CODE = "HIGH_AMOUNT";
    public static final BigDecimal DEFAULT_THRESHOLD = new BigDecimal("5000");

    private final BigDecimal threshold;

    public HighAmountRule() {
        this(DEFAULT_THRESHOLD);
    }

    public HighAmountRule(BigDecimal threshold) {
        this.threshold = Objects.requireNonNull(threshold, "threshold");
    }

    @Override
    public String reasonCode() {
        return REASON_CODE;
    }

    @Override
    public List<Transaction> apply(List<Transaction> transactions) {
        List<Transaction> flagged = new ArrayList<>();
        for (Transaction transaction : transactions) {
            if (transaction.amount().compareTo(threshold) >= 0) {
                flagged.add(transaction);
            }
        }
        return flagged;
    }
}
