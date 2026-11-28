package com.fraudreview.simulator;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One synthetic card transaction. {@code cardId} is already masked (e.g. CARD-001).
 */
public record Transaction(
        String transactionId,
        String cardId,
        String merchant,
        BigDecimal amount,
        Instant timestamp
) {
}
