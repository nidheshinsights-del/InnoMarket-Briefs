#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

if [[ -f .env ]]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
else
  echo "Create backend/.env from backend/.env.example before running locally." >&2
  exit 1
fi

echo "Starting Market Briefings backend on http://localhost:8080"

MVN_CMD="./mvnw"
if [[ ! -x "$MVN_CMD" ]]; then
  MVN_CMD="mvn"
fi

$MVN_CMD -q -DskipTests compile \
  org.springframework.boot:spring-boot-maven-plugin:4.0.8:run
