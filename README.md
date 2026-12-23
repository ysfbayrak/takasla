# Takasla

Takasla lets two people exchange secondhand items. An offer can include several items and a cash difference in Turkish lira (TRY). The participants arrange payments and shipping outside the application.

Spring Boot serves the React interface and the REST API. Spring JDBC connects to PostgreSQL. The interface, built-in messages and documentation use English. Members can write in any language.

## Database scripts

The database starts from these scripts. `db/init.sh` runs V1, the role script and V2 in one transaction when the database volume is first created.

| File | Contents |
|---|---|
| `db/migrations/V1__schema.sql` | Twelve tables, primary, foreign, unique and check constraints, eight indexes and the `user_ratings` view |
| `db/role.sql` | Application role `takasla_app` with the minimum table privileges |
| `db/migrations/V2__phase3.sql` | Cascading foreign keys, three triggers, the `listing_details` and `offer_details` views and two stored procedures |
| `db/dev.sql` | Sample data for all listing and offer states and four deal states |
| `db/tests/` | Schema, Phase III and index plan tests |

## Run with Docker Compose

Use Docker Engine or Docker Desktop with Compose v2 and OpenSSL. The commands work on Linux and macOS. On Windows, run them in WSL. The first build requires internet access. Run the commands from the project root.

1. Create local credentials. This command retains existing values. Keep the file private.

```sh
(
  set -eu
  umask 077
  touch .env
  chmod 600 .env
  for key in POSTGRES_PASSWORD APP_DB_PASSWORD; do
    grep -q "^${key}=" .env || printf '%s=%s\n' "$key" "$(openssl rand -hex 24)" >> .env
  done
  grep -q '^JWT_SECRET=' .env || printf 'JWT_SECRET=%s\n' "$(openssl rand -base64 48)" >> .env
)
```

2. Check the configuration. A successful check produces no output.

```sh
docker compose config -q
```

3. Build and start the services. For a V1 database, follow the upgrade instructions below first.

```sh
docker compose up --build -d
docker compose ps
```

4. Open [Takasla](http://localhost:8080). A fresh database contains no listings.
5. Open a private browser window for a second account.
6. Select **Sign in**, then **Create account** in each window.
7. Use **Post a listing** to publish one item per account.
8. Find the other item under **Explore** and select **Make an offer**.
9. Open **My trades** in the other window. Select **Refresh**, then **Accept**.
10. Enter a tracking number for each outgoing shipment.
11. Select **Confirm receipt** after each delivery.
12. Rate the other participant once both parties confirm receipt.

The dashboard refreshes every 20 seconds while the tab is visible. Use `docker compose logs app db` to inspect startup errors. Run `docker compose stop` to stop the services and retain the database.

### Existing installations

Keep the existing .env file and database volume. Back up the database before an upgrade.
For V1 only, stop the application and apply [Phase III](docs/PHASE3_DATABASE.md) once before starting the new build.
If the V1 application role is missing, run `/setup/role.sql` in the database container before V2.
The existing takasla_app password must match APP_DB_PASSWORD.

```sh
docker compose stop app
docker compose up -d --wait db
docker compose exec -T db psql -X -1 -v ON_ERROR_STOP=1 -U postgres -d takasla -f /migrations/V2__phase3.sql
docker compose up --build -d app
```

For a database already on V2, only run `docker compose up --build -d app`.

### Administrator access

Register a separate account. Replace the example address with the verified email of that account. Run this command only on your development database. Expect `UPDATE 1`.

```sh
docker compose exec -T db psql -U postgres -d takasla -v ON_ERROR_STOP=1 <<'SQL'
UPDATE users SET role='Admin' WHERE email='moderator@example.org';
SQL
```

Refresh the page and open **Admin** to review reports and manage suspensions.

### Optional sample data

Run this command once on a development database. It adds six accounts, nineteen listings, ten offers and five deals in different states. Each sample account signs in with its email and the password `Takasla123!`. Use `admin@takasla.test` for the administrator. The script stops without changes if the sample data already exists.

```sh
docker compose exec -T db psql -U postgres -d takasla < db/dev.sql
```

## Local build

Use JDK 21, Maven 3.9 and Node.js 22. Build the interface before packaging the application.

```sh
(cd web && npm ci && npm run build)
mvn package
```

For a separate PostgreSQL 17 instance, create an empty database named takasla. Use a local administrator for initial setup. Only source a trusted .env file. Skip the psql command if you already installed the schema and role.

```sh
set -a
. ./.env
set +a
psql -X -1 -v ON_ERROR_STOP=1 -d takasla -f db/tests/setup.sql
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/takasla
export SPRING_DATASOURCE_USERNAME=takasla_app
export SPRING_DATASOURCE_PASSWORD="$APP_DB_PASSWORD"
SERVER_ADDRESS=127.0.0.1 java -jar target/takasla-1.0.0.jar
```

[Architecture](docs/ARCHITECTURE.md) · [Test plan](docs/TEST_PLAN.md) · [Results](docs/TEST_RESULTS.md) · [Project status](docs/PROGRESS.md)