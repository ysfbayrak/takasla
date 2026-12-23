# Verification

Build the project as described in the README. Maven runs CoreTest to check participant identity, the deadlock retry limit and token signature verification.

## PostgreSQL and browser tests

Use a dedicated local PostgreSQL 17 cluster on Linux. Install psql, createdb, dropdb, curl, OpenSSL and Python 3. The administrator must have permission to create databases and roles.

Use a trusted .env file. APP_DB_PASSWORD must match the password for takasla_app if the role already exists. Configure PGUSER and PGPORT for your test cluster.

```sh
set -a
. ./.env
set +a
export PGUSER=postgres
export PGPORT=5432
sh tests/run.sh
```

The script creates an isolated database and removes it on exit. It retains the application role. Inspect target/test-server.log if a test fails.

For browser coverage, install Playwright and Chromium. Run the following commands from the project root.

```sh
npm install --prefix target/browser --no-audit playwright@1.66.1
target/browser/node_modules/.bin/playwright install chromium
NODE_PATH="$PWD/target/browser/node_modules" BROWSER_TEST=1 sh tests/run.sh
```

| Phase 2 scenario | Expected result |
|---|---|
| Two simultaneous acceptances share a listing | One deal remains. The other pending offer becomes Cancelled. |
| The sender offers another member’s listing | Access denied. |
| The sender edits an accepted offer | The server rejects the change. |
| A participant reviews an incomplete deal | The server rejects the review. |
| A third party sends a message | Access denied. |
| A test trigger rejects a notification | The exchange rolls back. The SQL log retains the attempted insert. |
| An owner removes a locked listing | The listing remains locked. |
| A participant cancels after shipment | The server rejects the cancellation. |

## API and language checks

The integration suite checks profile, listing, offer and notification fields. Only administrators receive moderation data. The suite also checks English filters and earlier notification content. The browser test checks the document language and follows English controls through a complete trade.

## Index plans

Run the query fixture in a local test cluster. The transaction rolls back the fixture schema.

```sh
psql -X -d postgres -f db/tests/plans.sql
```

Inspect each selected index, row count and execution time. These measurements cover individual SQL queries.
