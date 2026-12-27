#!/bin/sh
set -eu
# Runs only on the first initialization of the PostgreSQL volume.
for service in station reservation charging billing; do
  case "$service" in
    station) pw=$STATION_PASS ;;
    reservation) pw=$RESERVATION_PASS ;;
    charging) pw=$CHARGING_PASS ;;
    billing) pw=$BILLING_PASS ;;
  esac
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" -d postgres -v app="$service" -v pw="$pw" <<'SQL'
CREATE ROLE :"app" LOGIN PASSWORD :'pw';
CREATE DATABASE :"app" OWNER :"app";
REVOKE CONNECT ON DATABASE :"app" FROM PUBLIC;
GRANT CONNECT ON DATABASE :"app" TO :"app";
SQL
done
