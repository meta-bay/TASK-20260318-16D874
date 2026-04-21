#!/usr/bin/env zsh
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

docker_available=false
if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
  docker_available=true
fi

if command -v mvn >/dev/null 2>&1; then
  mvn -q test
else
  if [ "$docker_available" = true ]; then
    docker run --rm \
      -v "$SCRIPT_DIR":/workspace \
      -w /workspace \
      maven:3.9.9-eclipse-temurin-17 \
      mvn -q test
  else
    echo "Neither Maven nor a usable Docker daemon is available for running tests." >&2
    exit 1
  fi
fi

echo "Tests completed successfully."
