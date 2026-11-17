#!/usr/bin/env bash
# Creates one database and one login role per component (decision D1).
# Runs only on the first start with an empty data volume.
# Passwords come from environment variables (dev-only values in .env).
set -eo pipefail

create_app_database() {
  local database="$1"
  local role="$2"
  local password="$3"

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
    -v database="$database" -v role="$role" -v password="$password" <<'SQL'
CREATE ROLE :"role" LOGIN PASSWORD :'password';
CREATE DATABASE :"database" OWNER :"role";
REVOKE CONNECT ON DATABASE :"database" FROM PUBLIC;
SQL
}

create_app_database catalog catalog_app "${CATALOG_DB_PASSWORD:?CATALOG_DB_PASSWORD is required}"
create_app_database orders orders_app "${ORDERS_DB_PASSWORD:?ORDERS_DB_PASSWORD is required}"
create_app_database keycloak keycloak_app "${KEYCLOAK_DB_PASSWORD:?KEYCLOAK_DB_PASSWORD is required}"
