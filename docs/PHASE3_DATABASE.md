# Phase III database changes

PostgreSQL 17. The links below point to the exact SQL definitions in [V2](../db/migrations/V2__phase3.sql). Examples use the isolated [test fixtures](../db/tests/phase3.sql) at the relevant savepoint. Do not run the examples on live data.

## Installation

Fresh installations run V1, role setup and V2 in one transaction. For an existing V1 database, back it up and stop application writes. Use the schema owner. Confirm that takasla_app exists before applying V2. Run once from the project root.

```sh
psql -X -1 -v ON_ERROR_STOP=1 -d takasla -f db/migrations/V2__phase3.sql
```

The [grants](../db/migrations/V2__phase3.sql#L119-L132) give takasla_app SELECT on both views and EXECUTE on both procedures. All routines and views use caller privileges. PUBLIC cannot execute the new routines. A schema-only installation without takasla_app skips the grants. Apply the two GRANT statements after creating that role.

## Row triggers

Each trigger checks a new row or a change to its reference columns. Shared locks keep the checked parent rows stable until the transaction ends. Invalid relationships raise SQLSTATE 23514.

| Definition and purpose | Example | Expected result | Observed |
|---|---|---|---|
| [deal_requires_acceptance](../db/migrations/V2__phase3.sql#L15-L29) runs check_deal_offer before INSERT or UPDATE OF offer_id on deals. | `INSERT INTO deals(offer_id) VALUES (-2);` | Reject the pending offer. Accept a deal for accepted offer −1. | PASS. Pending insert and reassignment to a rejected offer failed. |
| [message_requires_participant](../db/migrations/V2__phase3.sql#L30-L45) runs check_message_author before INSERT or UPDATE OF offer_id, sender_user_id on messages. | `INSERT INTO messages(offer_id,sender_user_id,content) VALUES (-1,-3,'Hello');` | Reject a third party. Permit both participants. | PASS. Both participants wrote messages. Outsider inserts and edits failed. |
| [review_requires_completed_trade](../db/migrations/V2__phase3.sql#L46-L65) runs check_review_parties before INSERT or UPDATE OF deal_id, reviewer_user_id, reviewed_user_id on reviews. | `INSERT INTO reviews(deal_id,reviewer_user_id,reviewed_user_id,rating) VALUES (-1,-2,-1,4);` | Require a completed deal and its two participants. | PASS. Early and unrelated reviews failed. Both parties reviewed the completed deal. |

V1 still enforces distinct reviewers and recipients, rating bounds and one review per author per deal. Rolling back the trade savepoint removed the test deal, messages and reviews.

## Read-only views

| Definition and purpose | Example | Expected result | Observed |
|---|---|---|---|
| [listing_details](../db/migrations/V2__phase3.sql#L66-L72) joins listings, users and user_ratings. It aggregates image URLs by position for the catalog and owner dashboard. | `SELECT username, images, rating_score FROM listing_details WHERE listing_id=-1;` | One row for p3_a, images in position order and the received rating. | PASS. Images were first, second. The score was 4.00. Missing images and ratings returned NULL. |
| [offer_details](../db/migrations/V2__phase3.sql#L73-L84) joins both users and the optional deal. It aggregates items by offer_item_id. | `SELECT sender, receiver, deal_status, items FROM offer_details WHERE offer_id=-1;` | One row for p3_a and p3_b with the camera before the lens. | PASS. ShipmentPending and both item roles matched. Offer −2 had no deal and remained visible. |

Both views preserve xmin as the version string. The repositories retain visibility filters and caller-specific review selection. Writes to both views failed. The application had no view modification grants.

## Physical deletion

Only these V1 constraints change. Normal listing removal still sets Removed. The tests executed each DELETE as the database owner.

| Foreign key definition | Example | Expected result | Observed |
|---|---|---|---|
| [listing_images.listing_id](../db/migrations/V2__phase3.sql#L2-L5) REFERENCES listings(listing_id) ON DELETE CASCADE | `DELETE FROM listings WHERE listing_id=-4;` | Remove only that listing’s images. | PASS. Both images of listing −1 remained. |
| [favorites.listing_id](../db/migrations/V2__phase3.sql#L10-L13) REFERENCES listings(listing_id) ON DELETE CASCADE | `DELETE FROM listings WHERE listing_id=-5;` | Remove bookmarks for the deleted listing. | PASS. The same user’s other bookmark remained. |
| [favorites.user_id](../db/migrations/V2__phase3.sql#L7-L10) REFERENCES users(user_id) ON DELETE CASCADE | `DELETE FROM users WHERE user_id=-4;` | Remove bookmarks owned by that user. | PASS. Another user’s bookmark on listing −1 remained. |

Rollback restored the images and bookmarks. Referenced listings, offers and reviewed deals resisted deletion. No cascade reaches trade history, reviews or audit records.

## Procedures

| Definition and purpose | Example | Expected result | Observed |
|---|---|---|---|
| [notify_offer_parties(bigint, text)](../db/migrations/V2__phase3.sql#L85-L95) inserts one notification for each offer participant. | `CALL public.notify_offer_parties(-1,'Test notice');` | Notify users −1 and −2 only. | PASS. Exactly two rows appeared. An unknown offer raised P0002. Rollback removed both rows. |
| [cancel_conflicting_offers(bigint)](../db/migrations/V2__phase3.sql#L96-L118) locks a Locked or Removed listing, then locks competing pending offers in ID order. It cancels them and calls notify_offer_parties. | `CALL public.cancel_conflicting_offers(-2);` | Cancel offer −2, notify both parties once and preserve unrelated or final offers. | PASS. Repeating the call added no rows. An active listing raised 23514. Removal also cancelled conflicts. Rollback restored pending offers and removed notices. |

Neither procedure commits. Spring owns the transaction and deadlock retries. The JDBC gateway logs parameterized CALL statements independently. The injected notification failure rolled back acceptance while both CALL templates remained in the log.

## Verification

Run `sh tests/run.sh` against an isolated local test cluster after building the application. The runner executes schema.sql and phase3.sql before the HTTP tests.

PostgreSQL 17.12 passed both fresh installation and populated V1 upgrade checks. A migration rollback restored V1. Reapplication preserved the existing deal, review, rating and audit entry.

Catalog checks found 12 tables, 68 columns, 12 primary keys, 19 foreign keys, 6 unique constraints, 14 check constraints and 8 secondary indexes. Final counts were 3 views including user_ratings, 3 enabled non-internal triggers, 3 cascading foreign keys and 2 procedures.
