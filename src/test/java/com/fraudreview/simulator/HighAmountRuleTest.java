package com.fraudreview.simulator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HighAmountRuleTest {

    private final HighAmountRule rule = new HighAmountRule();

    @Test
    void flagsAmountAtAndAboveDefaultThreshold() {
        Transaction below = tx("A", "4999.99");
        Transaction at = tx("B", "5000");
        Transaction above = tx("C", "5000.01");

        List<Transaction> flagged = rule.apply(List.of(below, at, above));

        assertEquals(List.of(at, above), flagged);
    }

    @Test
    void respectsCustomThreshold() {
        HighAmountRule custom = new HighAmountRule(new BigDecimal("100"));
        Transaction low = tx("A", "99.99");
        Transaction high = tx("B", "100.00");

        assertEquals(List.of(high), custom.apply(List.of(low, high)));
    }

    @Test
    void reasonCodeIsStable() {
        assertEquals("HIGH_AMOUNT", rule.reasonCode());
        assertTrue(rule.apply(List.of()).isEmpty());
    }

    private static Transaction tx(String id, String amount) {
        return new Transaction(
                id,
                "CARD-001",
                "Shop",
                new BigDecimal(amount),
                Instant.parse("2024-06-15T10:00:00Z")
        );
    }
}
