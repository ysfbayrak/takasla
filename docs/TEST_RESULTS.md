# Test results

23 December 2026. Local Debian 13, Java 21, Maven 3.9.9, Node.js 22.14.0 and PostgreSQL 17.12.

| Check | Observation |
|---|---|
| Schema | 12 tables, 11 identity columns, eight secondary indexes and user_ratings. PostgreSQL rejected all 18 invalid operations with the expected error codes. |
| Ratings | Scores of 4 and 5 produced 4.50 and a count of two. A member without reviews had a null average and zero reviews. |
| Build | The React build and Maven package succeeded. All three unit tests passed. |
| Phase 2, page 15 | All eight scenarios passed. Two independent requests produced one deal. |
| Fault injection | The notification failure rolled back the offer, deal and listing changes. The log retained the statement. |
| Additional coverage | Multi-item offers, stale edits, rejection, cancellation, moderation, suspension and profile ratings passed. |
| API compatibility | The package refactor preserved all 20 HTTP method and path combinations. Both builds passed the JSON field checks. |
| English interface | The language check, English controls, historical category and condition filters, and notification checks passed. |
| Playwright and Chromium 147 | Two sessions completed registration, listing, negotiation, shipping, delivery and review. The mobile viewport measured 390 × 844 pixels. |
| Docker Compose 5.8.1 | Both services started in an isolated project. Four sample listings survived a restart. The page declared English and displayed the English title. |

## Index observations

The fixture inserted 30,000 listings and 10,000 deals. PostgreSQL used all eight intended indexes. Individual execution times ranged from 0.007 to 0.087 ms in one run of the English build.

The earlier run on 22 December recorded 0.008 to 0.095 ms. The refactor run recorded 0.009 to 0.099 ms. These single runs do not establish a speed difference. They exclude network and rendering time. The two-second search target under standard load remains unverified.

## Phase III

PostgreSQL 17.12 passed the new object tests on a fresh database and after a populated V1 upgrade. The migration rollback restored V1. The unit, HTTP, concurrency, SQL logging and Chromium regressions passed. See [Phase III database changes](PHASE3_DATABASE.md) for object-level results.
