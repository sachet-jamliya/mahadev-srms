#!/usr/bin/env bash
# Restores a backup made by scripts/backup.sh (or scripts/import-local-data.sh) into the Docker setup.
# This REPLACES the current database and documents in Docker.
#   scripts/restore.sh backups/srms-20261201-180000.tar.gz
set -euo pipefail
cd "$(dirname "$0")/.."

archive="${1:?Usage: scripts/restore.sh backups/srms-<date>.tar.gz}"
[ -f "$archive" ] || { echo "No such file: $archive"; exit 1; }

read -r -p "This replaces the database and documents in Docker with $archive. Continue? [y/N] " answer
[ "$answer" = "y" ] || [ "$answer" = "Y" ] || { echo "Cancelled."; exit 1; }

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
tar -xzf "$archive" -C "$work"
dir=$(find "$work" -mindepth 1 -maxdepth 1 -type d | head -1)

echo "Stopping the app..."
docker compose up -d mysql
docker compose stop app >/dev/null 2>&1 || true
until docker compose exec -T mysql sh -c 'mysqladmin ping -uroot -p"$MYSQL_ROOT_PASSWORD" --silent 2>/dev/null'; do sleep 2; done

echo "Loading database..."
docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "DROP DATABASE IF EXISTS srms" 2>/dev/null &&
   mysql -uroot -p"$MYSQL_ROOT_PASSWORD" 2>/dev/null &&
   mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "GRANT ALL ON srms.* TO \"$MYSQL_USER\"@\"%\"" 2>/dev/null' \
  < "$dir/database.sql"

echo "Copying documents..."
docker compose create app >/dev/null 2>&1 || true
docker compose run --rm --no-deps --user root --entrypoint sh app -c 'rm -rf /data/documents/* /data/documents/.[!.]* 2>/dev/null; true'
if [ -d "$dir/documents" ]; then
  docker compose cp "$dir/documents/." app:/data/documents/ >/dev/null
fi
# Files copied in belong to the host user; hand them to the app's user.
docker compose run --rm --no-deps --user root --entrypoint chown app -R srms:srms /data/documents

echo "Starting the app..."
docker compose up -d app
echo "Restore complete."
