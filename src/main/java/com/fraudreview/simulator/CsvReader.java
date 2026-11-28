package com.fraudreview.simulator;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads {@code transaction_id,card_id,merchant,amount,timestamp} with no quoting.
 * Merchants in the sample file do not contain commas.
 */
public final class CsvReader {

    public List<Transaction> read(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        List<Transaction> transactions = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            if (i == 0 && line.toLowerCase().startsWith("transaction_id")) {
                continue;
            }
            String[] parts = line.split(",", -1);
            if (parts.length != 5) {
                throw new IllegalArgumentException(
                        "Expected 5 columns at line " + (i + 1) + ": " + line);
            }
            transactions.add(new Transaction(
                    parts[0].trim(),
                    parts[1].trim(),
                    parts[2].trim(),
                    new BigDecimal(parts[3].trim()),
                    Instant.parse(parts[4].trim())
            ));
        }
        return transactions;
    }
}
