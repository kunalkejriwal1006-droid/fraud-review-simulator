package com.fraudreview.simulator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes the audit CSV: one row per flagged transaction.
 */
public final class CsvWriter {

    public static final String HEADER =
            "transaction_id,card_id,merchant,amount,timestamp,reason_codes";

    public void write(Path path, List<FlaggedTransaction> rows) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (FlaggedTransaction row : rows) {
            lines.add(String.join(",",
                    row.transactionId(),
                    row.cardId(),
                    row.merchant(),
                    row.amount().toPlainString(),
                    row.timestamp().toString(),
                    row.joinedReasonCodes()
            ));
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }
}
