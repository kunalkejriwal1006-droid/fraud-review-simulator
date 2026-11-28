package com.fraudreview.simulator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DuplicateRuleTest {

    private final DuplicateRule rule = new DuplicateRule();

    @Test
    void flagsLaterOccurrencesOfSameCardMerchantAmount() {
        Transaction first = tx("T1", "CARD-001", "Cafe", "4.50", "2024-06-15T10:00:00Z");
        Transaction later = tx("T2", "CARD-001", "Cafe", "4.50", "2024-06-15T11:00:00Z");
        Transaction differentAmount = tx("T3", "CARD-001", "Cafe", "5.00", "2024-06-15T12:00:00Z");

        List<Transaction> flagged = rule.apply(List.of(later, first, differentAmount));

        assertEquals(List.of(later), flagged);
        assertEquals("REPEAT_FINGERPRINT", rule.reasonCode());
    }

    @Test
    void doesNotFlagWhenCardOrMerchantDiffers() {
        Transaction a = tx("T1", "CARD-001", "Cafe", "10.00", "2024-06-15T10:00:00Z");
        Transaction otherCard = tx("T2", "CARD-002", "Cafe", "10.00", "2024-06-15T10:01:00Z");
        Transaction otherMerchant = tx("T3", "CARD-001", "Deli", "10.00", "2024-06-15T10:02:00Z");

        assertEquals(List.of(), rule.apply(List.of(a, otherCard, otherMerchant)));
    }

    @Test
    void treatsChronologicalOrderEvenIfInputIsShuffled() {
        Transaction second = tx("T-B", "CARD-009", "Sport", "99.99", "2024-06-15T10:08:00Z");
        Transaction first = tx("T-A", "CARD-009", "Sport", "99.99", "2024-06-15T10:00:00Z");

        assertEquals(List.of(second), rule.apply(List.of(second, first)));
    }

    @Test
    void fingerprintIsStableForSameBusinessKey() {
        Transaction a = tx("T1", "CARD-001", "Cafe", "4.50", "2024-06-15T10:00:00Z");
        Transaction b = tx("T2", "CARD-001", "Cafe", "4.50", "2024-06-15T11:00:00Z");
        assertEquals(DuplicateRule.fingerprint(a), DuplicateRule.fingerprint(b));
    }

    private static Transaction tx(String id, String card, String merchant, String amount, String timestamp) {
        return new Transaction(id, card, merchant, new BigDecimal(amount), Instant.parse(timestamp));
    }
}
