#!/usr/bin/env bash
# Builds the app image for both chip types (Intel/AMD PCs and Apple Macs) and pushes it to Docker Hub,
# so other machines can run it with "docker compose pull" without the source code.
#   scripts/publish.sh <dockerhub-user>/mahadev-srms <version>
#   e.g. scripts/publish.sh yourname/mahadev-srms 1.0.0
# Log in first with:  docker login
# The image holds the app only: no database, no documents, no .env passwords.
set -euo pipefail
cd "$(dirname "$0")/.."

repo="${1:?Usage: scripts/publish.sh <dockerhub-user>/mahadev-srms <version>}"
version="${2:?Usage: scripts/publish.sh <dockerhub-user>/mahadev-srms <version>  (e.g. 1.0.0)}"
[[ "$repo" == */* ]] || { echo "Image name must include your Docker Hub user, e.g. yourname/mahadev-srms"; exit 1; }
[[ "$version" =~ ^[0-9A-Za-z._-]+$ ]] || { echo "Version may only use letters, digits, '.', '_' and '-'"; exit 1; }

# Building for two chip types at once needs a "docker-container" builder; create it once.
builder=srms-builder
if ! docker buildx inspect "$builder" >/dev/null 2>&1; then
  echo "Creating build helper '$builder' (one time)..."
  docker buildx create --name "$builder" --driver docker-container >/dev/null
fi

echo "Building and pushing $repo:$version (and :latest) for Intel/AMD and Apple chips..."
docker buildx build --builder "$builder" \
  --platform linux/amd64,linux/arm64 \
  --tag "$repo:$version" --tag "$repo:latest" \
  --push .

echo
echo "Published $repo:$version"
echo "On the other machine set APP_IMAGE=$repo:$version in .env, then run:"
echo "  docker compose pull && docker compose up -d"
