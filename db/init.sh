#!/bin/sh
set -eu
psql -X -v ON_ERROR_STOP=1 --single-transaction -U postgres -d takasla \
    -f /migrations/V1__schema.sql
psql -X -v ON_ERROR_STOP=1 --single-transaction -U postgres -d takasla -f /setup/role.sql
