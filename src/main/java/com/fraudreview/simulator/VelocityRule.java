package com.fraudreview.simulator;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Flags a card that fires more than {@code maxTransactions} charges inside a
 * sliding time window (possible stolen-card burst). Processed per card in
 * chronological order.
 */
public final class VelocityRule implements Rule {

    public static final String REASON_CODE = "HIGH_VELOCITY";
    public static final int DEFAULT_MAX_TRANSACTIONS = 3;
    public static final Duration DEFAULT_WINDOW = Duration.ofMinutes(10);

    private final int maxTransactions;
    private final Duration window;

    public VelocityRule() {
        this(DEFAULT_MAX_TRANSACTIONS, DEFAULT_WINDOW);
    }

    public VelocityRule(int maxTransactions, Duration window) {
        if (maxTransactions < 1) {
            throw new IllegalArgumentException("maxTransactions must be at least 1");
        }
        this.maxTransactions = maxTransactions;
        this.window = window;
    }

    @Override
    public String reasonCode() {
        return REASON_CODE;
    }

    @Override
    public List<Transaction> apply(List<Transaction> transactions) {
        List<Transaction> chronological = transactions.stream()
                .sorted(Comparator.comparing(Transaction::timestamp)
                        .thenComparing(Transaction::transactionId))
                .toList();

        Map<String, Deque<Instant>> timestampsByCard = new HashMap<>();
        List<Transaction> flagged = new ArrayList<>();

        for (Transaction transaction : chronological) {
            Deque<Instant> recent = timestampsByCard.computeIfAbsent(
                    transaction.cardId(), card -> new ArrayDeque<>());
            Instant cutoff = transaction.timestamp().minus(window);
            while (!recent.isEmpty() && recent.peekFirst().isBefore(cutoff)) {
                recent.removeFirst();
            }
            recent.addLast(transaction.timestamp());
            if (recent.size() > maxTransactions) {
                flagged.add(transaction);
            }
        }
        return flagged;
    }
}
