#!/usr/bin/env bash
# Backs up the Docker setup: the whole database plus every uploaded document, into one dated file:
#   backups/srms-YYYYMMDD-HHMMSS.tar.gz
# Run from anywhere while the app is running:  scripts/backup.sh
set -euo pipefail
cd "$(dirname "$0")/.."

stamp=$(date +%Y%m%d-%H%M%S)
work="backups/srms-$stamp"
mkdir -p "$work"

echo "Saving database..."
docker compose exec -T mysql sh -c \
  'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --databases srms 2>/dev/null' \
  > "$work/database.sql"

echo "Saving uploaded documents..."
docker compose cp app:/data/documents "$work/documents" >/dev/null

tar -czf "backups/srms-$stamp.tar.gz" -C backups "srms-$stamp"
rm -rf "$work"
echo "Backup written to backups/srms-$stamp.tar.gz"
