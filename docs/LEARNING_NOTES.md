# Engineering notes

## Database constraints

CHECK constrains values in one row. UNIQUE prevents duplicate keys across rows. Positions 1 through 5 and a unique listing-position pair limit a listing to five images.

A LEFT JOIN retains members who have no reviews. COUNT(review_id) ignores the null row produced by an unmatched join. A rollback reverses row changes but does not rewind PostgreSQL identity sequences.

## Transactions

SELECT FOR UPDATE blocks conflicting writes until the transaction ends. The service checks availability after acquiring locks. The xmin field identifies the row version that the receiver reviewed.

PostgreSQL reports a deadlock with SQLSTATE 40P01. Writes retries outside UnitOfWork after rollback. A separate logging pool retains failed attempts at the cost of an extra write per statement.

## Review questions

1. Why can two different offers refer to the same listing despite a unique deal per offer?
2. How does the service order account locks?
3. What prevents acceptance of a stale proposal?
4. Why does the log survive rollback?
5. Which lock protects simultaneous delivery confirmations?
6. How do OfferController and OfferService divide their responsibilities?
7. Which mapping can break if a query changes a column alias?
8. Why must a deadlock retry start a new transaction?
