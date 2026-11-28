package com.fraudreview.simulator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Flags a transaction when the same card, merchant, and amount have already
 * been seen (possible double-charge or replay). The first occurrence is not
 * flagged. Fingerprints are stored in an LRU cache so memory stays bounded.
 */
public final class DuplicateRule implements Rule {

    public static final String REASON_CODE = "REPEAT_FINGERPRINT";

    private final int cacheCapacity;

    public DuplicateRule() {
        this(LruCache.DEFAULT_CAPACITY);
    }

    public DuplicateRule(int cacheCapacity) {
        this.cacheCapacity = cacheCapacity;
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

        LruCache<String, Boolean> seen = new LruCache<>(cacheCapacity);
        List<Transaction> flagged = new ArrayList<>();

        for (Transaction transaction : chronological) {
            String fingerprint = fingerprint(transaction);
            if (seen.get(fingerprint) != null) {
                flagged.add(transaction);
            } else {
                seen.put(fingerprint, Boolean.TRUE);
            }
        }
        return flagged;
    }

    /**
     * Fingerprint of {@code card_id|merchant|amount}. Stored as the concatenated
     * string (not a 32-bit hash) so two different triples cannot collide in the cache.
     */
    static String fingerprint(Transaction transaction) {
        return transaction.cardId()
                + "|"
                + transaction.merchant()
                + "|"
                + transaction.amount().stripTrailingZeros().toPlainString();
    }
}
