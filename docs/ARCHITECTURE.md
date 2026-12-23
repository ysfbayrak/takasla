# System architecture

Spring Boot serves the React interface and the REST API from the same origin. Spring Security checks bearer tokens before Spring MVC dispatches a request.

## Components

| Component | Responsibility |
|---|---|
| web/src/main.jsx | Session, search, listings, favorites, profiles and notifications |
| web/src/ui.jsx | Listing forms, images and item selection |
| web/src/Trade.jsx | Negotiation, shipments, reviews and moderation |
| config and security | BCrypt password hashes, signed JSON Web Tokens (JWTs), role and suspension checks |
| controller | Six REST controllers validate input and call services |
| service | Business rules, transactions and deadlock retries |
| repository | Parameterized SQL, Spring JDBC row mapping and query logging |
| model | Participants, account state and locked records |
| dto | Request and response data transfer objects |
| exception | HTTP status codes and English error messages |

DashboardService reads an account snapshot under repeatable-read isolation. It includes moderation data only for administrators. LegacyLabels translates earlier system values when reading records. The application preserves member content.

## Accepting an offer

1. OfferController passes the request to OfferService through Writes.
2. The service checks the receiver and locks both account rows in ascending ID order.
3. It checks for suspended accounts and locks the listings in ascending ID order.
4. It verifies ownership and availability on both sides of the offer.
5. OfferRepository locks the offer. The service checks its Pending status and compares its xmin version with the submitted version.
6. The transaction marks the offer Accepted, creates a ShipmentPending deal and locks all associated listings.
7. It cancels conflicting pending offers and records notifications before commit.

A failure rolls back the exchange. Writes retries a PostgreSQL deadlock in a fresh transaction, with three attempts in total. Sql records each statement template and timestamp through a separate connection pool before execution. The log excludes parameter values and its own insert statements.

## Delivery and reviews

Before shipment, cancellation returns the listings to Active. After shipment, a dispute keeps the listings locked. An administrator can resume the trade without confirming delivery for either party.

Two tracking numbers move the deal to InTransit. Two receipt confirmations move it to Completed and the listings to Traded. The user_ratings view calculates the average and count of received reviews.

## Phase III database objects

The repository reads catalog and offer data from listing_details and offer_details. Spring retains participant filtering and the transaction boundary. Stored procedures cancel conflicting offers and notify both parties. Three triggers validate deals, messages and reviews. Physical deletion cascades only to listing images and favorites. See [Phase III database changes](PHASE3_DATABASE.md).
