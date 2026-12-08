#!/usr/bin/env bash
# One-time: copies the data from your development setup (local MySQL database "srms" and the
# data/customer-documents folder) into the Docker setup, so Docker starts with all current customers,
# scooters, invoices and documents. It asks for your LOCAL MySQL root password.
#   scripts/import-local-data.sh
set -euo pipefail
cd "$(dirname "$0")/.."

command -v mysqldump >/dev/null || { echo "mysqldump not found (it comes with the MySQL client)."; exit 1; }

stamp=$(date +%Y%m%d-%H%M%S)
work="backups/local-import-$stamp"
mkdir -p "$work"

echo "Exporting local MySQL database 'srms' (enter your local MySQL root password)..."
mysqldump -uroot -p --single-transaction --routines --databases srms > "$work/database.sql"

if [ -d data/customer-documents ]; then
  cp -R data/customer-documents "$work/documents"
fi

tar -czf "backups/local-import-$stamp.tar.gz" -C backups "local-import-$stamp"
rm -rf "$work"
echo "Local data packed into backups/local-import-$stamp.tar.gz"

scripts/restore.sh "backups/local-import-$stamp.tar.gz"
