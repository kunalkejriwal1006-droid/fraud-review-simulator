package com.fraudreview.simulator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VelocityRuleTest {

    private final VelocityRule rule = new VelocityRule();

    @Test
    void flagsFourthAndLaterTransactionsInsideTenMinuteWindow() {
        Transaction t1 = ride("V1", "12:00:00Z");
        Transaction t2 = ride("V2", "12:02:00Z");
        Transaction t3 = ride("V3", "12:04:00Z");
        Transaction t4 = ride("V4", "12:06:00Z");
        Transaction t5 = ride("V5", "12:08:00Z");

        List<Transaction> flagged = rule.apply(List.of(t5, t3, t1, t4, t2));

        assertEquals(List.of(t4, t5), flagged);
        assertEquals("HIGH_VELOCITY", rule.reasonCode());
    }

    @Test
    void doesNotFlagWhenWindowSlidesPastOlderCharges() {
        Transaction t1 = ride("V1", "12:00:00Z");
        Transaction t2 = ride("V2", "12:02:00Z");
        Transaction t3 = ride("V3", "12:04:00Z");
        Transaction later = ride("V4", "12:15:00Z");

        assertEquals(List.of(), rule.apply(List.of(t1, t2, t3, later)));
    }

    @Test
    void countsPerCardIndependently() {
        Transaction a1 = tx("A1", "CARD-A", "12:00:00Z");
        Transaction b1 = tx("B1", "CARD-B", "12:01:00Z");
        Transaction a2 = tx("A2", "CARD-A", "12:02:00Z");
        Transaction b2 = tx("B2", "CARD-B", "12:03:00Z");
        Transaction a3 = tx("A3", "CARD-A", "12:04:00Z");
        Transaction b3 = tx("B3", "CARD-B", "12:05:00Z");

        assertEquals(List.of(), rule.apply(List.of(a1, b1, a2, b2, a3, b3)));
    }

    @Test
    void customMaxTransactions() {
        VelocityRule tight = new VelocityRule(1, Duration.ofMinutes(10));
        Transaction first = ride("V1", "12:00:00Z");
        Transaction second = ride("V2", "12:01:00Z");

        assertEquals(List.of(second), tight.apply(List.of(first, second)));
    }

    private static Transaction ride(String id, String time) {
        return tx(id, "CARD-010", time);
    }

    private static Transaction tx(String id, String card, String time) {
        return new Transaction(
                id,
                card,
                "RideShare",
                new BigDecimal("10.00"),
                Instant.parse("2024-06-15T" + time)
        );
    }
}
