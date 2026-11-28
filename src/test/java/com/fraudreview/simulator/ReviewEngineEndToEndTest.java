package com.fraudreview.simulator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewEngineEndToEndTest {

    @Test
    void sampleFileProducesExpectedFlagsAndSortedOutput() throws Exception {
        Path input = Path.of("data/transactions.csv");
        List<Transaction> transactions = new CsvReader().read(input);
        assertEquals(45, transactions.size());

        ReviewEngine engine = ReviewEngine.withDefaultRules();
        List<FlaggedTransaction> flagged = engine.review(transactions);

        Map<String, FlaggedTransaction> byId = flagged.stream()
                .collect(java.util.stream.Collectors.toMap(FlaggedTransaction::transactionId, row -> row));

        assertEquals(List.of("HIGH_AMOUNT"), byId.get("TXN-008").reasonCodes());
        assertEquals(List.of("HIGH_AMOUNT"), byId.get("TXN-009").reasonCodes());
        assertEquals(List.of("HIGH_AMOUNT"), byId.get("TXN-010").reasonCodes());
        assertEquals(List.of("REPEAT_FINGERPRINT"), byId.get("TXN-014").reasonCodes());
        assertEquals(List.of("REPEAT_FINGERPRINT"), byId.get("TXN-017").reasonCodes());
        assertEquals(List.of("HIGH_VELOCITY"), byId.get("TXN-021").reasonCodes());
        assertEquals(List.of("HIGH_VELOCITY"), byId.get("TXN-022").reasonCodes());
        assertEquals(List.of("HIGH_VELOCITY", "REPEAT_FINGERPRINT"), byId.get("TXN-026").reasonCodes());
        assertEquals(List.of("HIGH_AMOUNT", "HIGH_VELOCITY"), byId.get("TXN-036").reasonCodes());
        assertEquals(List.of("REPEAT_FINGERPRINT"), byId.get("TXN-041").reasonCodes());
        assertEquals(List.of("REPEAT_FINGERPRINT"), byId.get("TXN-044").reasonCodes());
        assertEquals(List.of("HIGH_AMOUNT", "REPEAT_FINGERPRINT"), byId.get("TXN-045").reasonCodes());

        assertFalse(byId.containsKey("TXN-001"));
        assertFalse(byId.containsKey("TXN-013"));
        assertFalse(byId.containsKey("TXN-042"));
        assertFalse(byId.containsKey("TXN-016"));

        List<FlaggedTransaction> expectedOrder = flagged.stream()
                .sorted(Comparator.comparing(FlaggedTransaction::timestamp)
                        .thenComparing(FlaggedTransaction::transactionId))
                .toList();
        assertEquals(expectedOrder, flagged);

        Map<String, Long> counts = engine.countByReason(flagged);
        assertEquals(6L, counts.get("HIGH_AMOUNT"));
        assertEquals(10L, counts.get("REPEAT_FINGERPRINT"));
        assertEquals(4L, counts.get("HIGH_VELOCITY"));
        assertEquals(17, flagged.size());
    }

    @Test
    void csvRoundTripWritesJoinedReasons(@TempDir Path tempDir) throws Exception {
        Path input = Path.of("data/transactions.csv");
        List<FlaggedTransaction> flagged = ReviewEngine.withDefaultRules()
                .review(new CsvReader().read(input));

        Path output = tempDir.resolve("flagged.csv");
        new CsvWriter().write(output, flagged);
        List<String> lines = Files.readAllLines(output);

        assertEquals(CsvWriter.HEADER, lines.get(0));
        assertEquals(flagged.size() + 1, lines.size());
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("TXN-026,") && line.endsWith("HIGH_VELOCITY;REPEAT_FINGERPRINT")));
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("TXN-036,") && line.endsWith("HIGH_AMOUNT;HIGH_VELOCITY")));

        List<String> ids = IntStream.range(1, lines.size())
                .mapToObj(i -> lines.get(i).split(",", -1)[0])
                .toList();
        assertEquals(flagged.stream().map(FlaggedTransaction::transactionId).toList(), ids);
    }
}
