#!/bin/sh
# Se ejecuta una sola vez, al inicializar el volumen de PostgreSQL.
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set=app_password="$DB_APP_PASSWORD" <<'SQL'
CREATE ROLE u3_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';
GRANT CONNECT ON DATABASE practicas TO u3_app;
GRANT USAGE, CREATE ON SCHEMA public TO u3_app;
-- Base exclusiva para pruebas: su esquema se crea y elimina en cada ejecución,
-- por eso nunca se usa la base "practicas" con los datos de demostración.
CREATE DATABASE practicas_test OWNER u3_app;
SQL
