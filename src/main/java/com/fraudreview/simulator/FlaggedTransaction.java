package com.fraudreview.simulator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * One audit row. A transaction that matches several rules appears once, with
 * reason codes joined by {@code ;} in alphabetical order.
 */
public record FlaggedTransaction(
        String transactionId,
        String cardId,
        String merchant,
        BigDecimal amount,
        Instant timestamp,
        List<String> reasonCodes
) {
    public String joinedReasonCodes() {
        return String.join(";", reasonCodes);
    }
}
