# fraud-review-simulator

A small **Java 17** program that reads a CSV of **synthetic** credit-card transactions, runs three independent review rules, and writes an auditable CSV of every flagged row with a reason code. It is a teaching/demo simulator, not a fraud model.

All card identifiers are already masked (`CARD-001`, `CARD-002`, …). There are no real PAN values or personal data.

## What it does

1. Load `data/transactions.csv`.
2. Run `HighAmountRule`, `DuplicateRule`, and `VelocityRule` in parallel (`ExecutorService`).
3. Merge matches so **one transaction appears once** in the output. If several rules fire, reason codes are joined with `;` in alphabetical order (example: `HIGH_AMOUNT;HIGH_VELOCITY`).
4. Write `output/flagged_transactions.csv` sorted by `timestamp`, then `transaction_id`.
5. Print a short console summary (totals and counts per reason code).

## Why each rule exists

| Rule | Reason code | Why a reviewer would care |
|------|-------------|---------------------------|
| `HighAmountRule` | `HIGH_AMOUNT` | Large charges (default **≥ 5000**) are high-loss if they are unauthorized. |
| `DuplicateRule` | `REPEAT_FINGERPRINT` | The same card, merchant, and amount appearing again looks like a double charge or a replay. The **first** occurrence is not flagged. |
| `VelocityRule` | `HIGH_VELOCITY` | More than **3** transactions on one card inside **10 minutes** looks like a stolen-card burst. Only the transaction that **exceeds** the cap is flagged (4th, 5th, …). |

Each rule is its own class implementing `Rule`, so you can explain, test, and swap them independently.

## How to build and run

Requires **JDK 17** and **Maven**.

```bash
cd fraud-review-simulator

mvn test

mvn -q compile exec:java
```

Equivalent without the exec plugin (after `mvn -q compile`):

```bash
java -cp target/classes com.fraudreview.simulator.Main data/transactions.csv output/flagged_transactions.csv
```

Optional arguments: input path, then output path.

## Sample input

`data/transactions.csv` (45 rows) is built so the rules actually fire:

- Repeated identical charges (`CARD-009` SportingGoods 99.99, `CARD-001` CoffeeShop 4.50, `CARD-011` FastFood 11.50, …).
- High amounts (`TXN-008` 8900, `TXN-009` 5000 on the threshold, `TXN-010` 12500, …).
- Bursts within a few minutes (`CARD-010` five RideShare charges in eight minutes; `CARD-015` four FuelStop charges including a 7200 amount).

Header:

```text
transaction_id,card_id,merchant,amount,timestamp
```

Timestamps are ISO-8601 instants (`2024-06-15T12:06:00Z`).

## Sample output

`output/flagged_transactions.csv`:

```text
transaction_id,card_id,merchant,amount,timestamp,reason_codes
TXN-008,CARD-006,JewelryStore,8900.00,2024-06-15T09:15:00Z,HIGH_AMOUNT
...
TXN-026,CARD-011,FastFood,11.50,2024-06-15T12:33:00Z,HIGH_VELOCITY;REPEAT_FINGERPRINT
...
TXN-036,CARD-015,FuelStop,7200.00,2024-06-15T16:16:00Z,HIGH_AMOUNT;HIGH_VELOCITY
```

On the bundled sample file the console summary is:

- Total transactions: **45**
- Total flagged: **17**
- `HIGH_AMOUNT`: **6**
- `REPEAT_FINGERPRINT`: **10**
- `HIGH_VELOCITY`: **4**

(A multi-reason row is counted once in “total flagged” and once per reason in the per-code counts.)

## Design notes

**LRU cache.** `DuplicateRule` only needs to remember fingerprints it has already seen (`card_id|merchant|amount`). An unbounded `HashSet` would grow with every distinct triple. `LruCache` is a `LinkedHashMap` with `accessOrder=true` and `removeEldestEntry` when size exceeds **128**. `get` / `put` update recency; the eldest unused fingerprint is dropped. Methods are `synchronized` so the cache is safe if a future caller shares it across threads. Eviction is a deliberate trade-off: a duplicate whose first fingerprint already aged out of the cache will not be flagged. The cache key is the fingerprint string itself, not a 32-bit hash, so different triples cannot collide.

**ExecutorService.** The three rules do not depend on each other’s results, so `ReviewEngine` submits one task per rule on a fixed pool, waits on `Future.get()`, then shuts the pool down (`shutdown` + `awaitTermination`, then `shutdownNow` if needed). Parallelism is **rules in parallel over the same list**, not splitting the CSV across threads.

**Ordering and determinism.**

- `DuplicateRule` and `VelocityRule` sort a **local copy** by timestamp, then `transaction_id`, before they walk the list. Each rule owns its maps/deques; they never mutate the shared input (`List.copyOf` in the engine).
- Merge uses a `TreeSet` per transaction so reason codes always sort the same way (`HIGH_AMOUNT` before `HIGH_VELOCITY` before `REPEAT_FINGERPRINT`).
- The final CSV is sorted by timestamp, then `transaction_id`, so thread completion order cannot change the file.

## Limitations

- **Synthetic data only.** This is not connected to a bank, a card network, or production PII.
- **Simple rules.** No ML, no device/IP/geo, no merchant risk scores, no account history beyond this file.
- **Fingerprint cache eviction**: if more than 128 distinct (card, merchant, amount) triples appear, older fingerprints drop out of the LRU cache and a later duplicate may be missed.
- **CSV parser** does not support quoted commas. Keep merchants simple.
- **Not a real-time fraud system.** It batch-reads a file. Velocity uses only timestamps in that file.

## Project layout

```text
src/main/java/com/fraudreview/simulator/
  Main.java
  Transaction.java
  FlaggedTransaction.java
  Rule.java
  HighAmountRule.java
  DuplicateRule.java
  VelocityRule.java
  LruCache.java
  CsvReader.java
  CsvWriter.java
  ReviewEngine.java
src/test/java/com/fraudreview/simulator/
  tests for each rule, LruCache, and an end-to-end sample run
data/transactions.csv
output/flagged_transactions.csv
```
