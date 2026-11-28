package com.fraudreview.simulator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Runs each {@link Rule} on the full transaction list in parallel, then merges
 * reason codes into a deterministic, sorted audit list.
 */
public final class ReviewEngine {

    private final List<Rule> rules;

    public ReviewEngine(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    public static ReviewEngine withDefaultRules() {
        return new ReviewEngine(List.of(
                new HighAmountRule(),
                new DuplicateRule(),
                new VelocityRule()
        ));
    }

    public List<FlaggedTransaction> review(List<Transaction> transactions) {
        List<Transaction> snapshot = List.copyOf(transactions);
        int poolSize = Math.max(1, rules.size());
        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        try {
            List<Future<RuleResult>> futures = new ArrayList<>();
            for (Rule rule : rules) {
                futures.add(executor.submit(() -> new RuleResult(rule.reasonCode(), rule.apply(snapshot))));
            }

            Map<String, TreeSet<String>> reasonsById = new LinkedHashMap<>();
            Map<String, Transaction> byId = new LinkedHashMap<>();
            for (Transaction transaction : snapshot) {
                byId.put(transaction.transactionId(), transaction);
            }

            for (Future<RuleResult> future : futures) {
                RuleResult result = future.get();
                for (Transaction flagged : result.flagged()) {
                    reasonsById
                            .computeIfAbsent(flagged.transactionId(), id -> new TreeSet<>())
                            .add(result.reasonCode());
                }
            }

            List<FlaggedTransaction> output = new ArrayList<>();
            for (Map.Entry<String, TreeSet<String>> entry : reasonsById.entrySet()) {
                Transaction transaction = byId.get(entry.getKey());
                output.add(new FlaggedTransaction(
                        transaction.transactionId(),
                        transaction.cardId(),
                        transaction.merchant(),
                        transaction.amount(),
                        transaction.timestamp(),
                        List.copyOf(entry.getValue())
                ));
            }

            output.sort(Comparator.comparing(FlaggedTransaction::timestamp)
                    .thenComparing(FlaggedTransaction::transactionId));
            return output;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Review interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Rule failed", e.getCause());
        } finally {
            shutdownQuietly(executor);
        }
    }

    public Map<String, Long> countByReason(List<FlaggedTransaction> flagged) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Rule rule : rules) {
            counts.put(rule.reasonCode(), 0L);
        }
        for (FlaggedTransaction row : flagged) {
            for (String reason : row.reasonCodes()) {
                counts.merge(reason, 1L, Long::sum);
            }
        }
        return counts;
    }

    private static void shutdownQuietly(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
                if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                    System.err.println("Executor did not terminate");
                }
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private record RuleResult(String reasonCode, List<Transaction> flagged) {
    }
}
