#!/usr/bin/env bash
# Makes srms-deploy-<version>.zip: everything another machine needs to run a published image,
# without the source code: docker-compose.yml, scripts/, docs/docker.md and a .env.example with APP_IMAGE filled in.
#   scripts/make-deploy-package.sh <dockerhub-user>/mahadev-srms <version>
# The receiver copies .env.example to .env, sets passwords, then: docker login, docker compose pull, docker compose up -d
set -euo pipefail
cd "$(dirname "$0")/.."

repo="${1:?Usage: scripts/make-deploy-package.sh <dockerhub-user>/mahadev-srms <version>}"
version="${2:?Usage: scripts/make-deploy-package.sh <dockerhub-user>/mahadev-srms <version>}"

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
pkg="$work/srms"
mkdir -p "$pkg/scripts" "$pkg/docs" "$pkg/backups"

cp docker-compose.yml "$pkg/"
cp scripts/backup.sh scripts/restore.sh "$pkg/scripts/"
cp docs/docker.md "$pkg/docs/"
sed "s#^APP_IMAGE=.*#APP_IMAGE=$repo:$version#" .env.example > "$pkg/.env.example"

out="srms-deploy-$version.zip"
rm -f "$out"
(cd "$work" && zip -qr - srms) > "$out"
echo "Package written to $out (no source code, no data, no passwords)."
echo "Send it together with a backup file (scripts/backup.sh) if the other machine should get your data."
