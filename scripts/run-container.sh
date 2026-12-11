#!/bin/sh
set -eu

# Render supplies a PostgreSQL URL with credentials. JDBC gets credentials separately.
if [ -z "${CSS_DB_URL:-}" ] && [ -n "${RENDER_DATABASE_URL:-}" ]; then
    export CSS_DB_URL="jdbc:postgresql://${RENDER_DATABASE_URL##*@}"
fi
unset RENDER_DATABASE_URL
exec java -XX:MaxRAMPercentage=75 -jar app.jar
