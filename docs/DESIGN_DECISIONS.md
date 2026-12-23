# Design decisions

## Approved choices

The project owner selected Spring JDBC, Docker Compose and versioned SQL scripts. Phase 2 requires PostgreSQL and manually written queries. The project owner approved reuse of compatible authentication code and the separation of backend packages.

## Implementation choices

- Java 21 and Spring Boot 3.5.11 run the server. The earlier project used Java 17 and Spring Boot 4.1.0.
- The application reuses request validation, BCrypt password handling, token signing and error mapping. The login endpoint is /api/login.
- Tokens expire after one hour. Each authenticated request checks the current role and suspension state in PostgreSQL.
- Each account has one role. The application excludes shopping carts, orders, ORM persistence, embedded passwords and old signing keys.
- The executable JAR contains the React build. A separate frontend server is unnecessary.
- The currency is TRY. A positive amount means the sender pays the receiver. A negative amount reverses the direction.
- An administrator may remove a reported locked listing before shipment by cancelling the deal. After shipment, dispute resolution can resume the delivery process.
- Six controllers handle HTTP requests. Five repositories contain the domain queries. Sql provides common execution and logging. DataClassRowMapper maps result columns to typed records.
- English is the application language. Earlier built-in categories, item conditions and notifications display in English without a database migration.

## Schema updates

The team tracks applied SQL versions manually. Flyway would automate version tracking but would require another tool.

Keep V1 unchanged. Create a separate file for each new version. Add it to db/init.sh and db/tests/setup.sql in order. Back up existing databases. Apply each new script once with psql -X -1 -v ON_ERROR_STOP=1.
