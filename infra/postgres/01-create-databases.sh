#!/bin/sh
set -eu
psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set ON_ERROR_STOP=1 --set app_password="$APP_DB_PASSWORD" <<'SQL'
CREATE ROLE identity_app LOGIN PASSWORD :'app_password';
CREATE ROLE course_app LOGIN PASSWORD :'app_password';
CREATE ROLE quiz_app LOGIN PASSWORD :'app_password';
CREATE ROLE attempt_app LOGIN PASSWORD :'app_password';
CREATE DATABASE identity OWNER identity_app;
CREATE DATABASE course OWNER course_app;
CREATE DATABASE quiz OWNER quiz_app;
CREATE DATABASE attempt OWNER attempt_app;
REVOKE CONNECT ON DATABASE identity, course, quiz, attempt FROM PUBLIC;
GRANT CONNECT ON DATABASE identity TO identity_app;
GRANT CONNECT ON DATABASE course TO course_app;
GRANT CONNECT ON DATABASE quiz TO quiz_app;
GRANT CONNECT ON DATABASE attempt TO attempt_app;
SQL
