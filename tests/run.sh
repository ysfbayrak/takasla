#!/bin/sh
# Use a local PostgreSQL test cluster. Never reuse a live database.
set -eu
case "${PGHOST:-}" in ""|/*|127.0.0.1|localhost) ;; *) echo "Use local PostgreSQL" >&2; exit 1 ;; esac
: "${APP_DB_PASSWORD:?Set APP_DB_PASSWORD for the local takasla_app role}"
export TEST_DB="takasla_$$_test"
export SERVER_PORT="${SERVER_PORT:-18763}" SERVER_ADDRESS=127.0.0.1
export TEST_URL="http://127.0.0.1:$SERVER_PORT"
export SPRING_DATASOURCE_USERNAME=takasla_app SPRING_DATASOURCE_PASSWORD="$APP_DB_PASSWORD"
export SPRING_DATASOURCE_URL="jdbc:postgresql://127.0.0.1:${PGPORT:-5432}/$TEST_DB"
JWT_SECRET=$(openssl rand -base64 48)
export JWT_SECRET
if curl -s -o /dev/null "$TEST_URL"; then
    echo "Test port already in use" >&2
    exit 1
fi
createdb "$TEST_DB"
cleanup() {
    if [ -n "${app_pid:-}" ]; then
        kill "$app_pid" 2>/dev/null || true
        wait "$app_pid" || true
    fi
    dropdb "$TEST_DB"
}
trap cleanup EXIT
psql -qX -1 -v ON_ERROR_STOP=1 -d "$TEST_DB" -f db/tests/setup.sql
psql -qX -d "$TEST_DB" -f db/tests/schema.sql
psql -qX -d "$TEST_DB" -f db/tests/phase3.sql
psql -qX -d "$TEST_DB" -f db/dev.sql
java -jar target/takasla-1.0.0.jar >target/test-server.log 2>&1 &
app_pid=$!
for attempt in $(seq 1 30); do
    kill -0 "$app_pid"
    if curl -fs "$TEST_URL/api/catalog" >/dev/null; then break; fi
    sleep 1
done
kill -0 "$app_pid"
python3 tests/integration.py
if [ "${BROWSER_TEST:-0}" = 1 ]; then node tests/browser.cjs; fi
