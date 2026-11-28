package com.fraudreview.simulator;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * CLI: read synthetic transactions, run review rules, write an audit CSV.
 *
 * <pre>
 * java -cp target/classes com.fraudreview.simulator.Main [input.csv] [output.csv]
 * </pre>
 */
public final class Main {

    public static void main(String[] args) throws Exception {
        Path input = Path.of(args.length > 0 ? args[0] : "data/transactions.csv");
        Path output = Path.of(args.length > 1 ? args[1] : "output/flagged_transactions.csv");

        List<Transaction> transactions = new CsvReader().read(input);
        ReviewEngine engine = ReviewEngine.withDefaultRules();
        List<FlaggedTransaction> flagged = engine.review(transactions);
        new CsvWriter().write(output, flagged);

        printSummary(transactions.size(), flagged, engine.countByReason(flagged), input, output);
    }

    static void printSummary(
            int totalTransactions,
            List<FlaggedTransaction> flagged,
            Map<String, Long> counts,
            Path input,
            Path output
    ) {
        System.out.println("Fraud review simulator (synthetic data only)");
        System.out.println("Input:  " + input.toAbsolutePath());
        System.out.println("Output: " + output.toAbsolutePath());
        System.out.println("Total transactions: " + totalTransactions);
        System.out.println("Total flagged:      " + flagged.size());
        System.out.println("Counts by reason code:");
        counts.forEach((reason, count) -> System.out.println("  " + reason + ": " + count));
        System.out.println("A transaction with several matches is one CSV row; reasons are joined by ';'.");
    }
}
