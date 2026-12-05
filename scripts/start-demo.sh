#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../backend"
if [ -z "${DEMO_PASSWORD:-}" ]; then
  read -r -s -p "Choose a local demo password (at least 8 characters): " DEMO_PASSWORD
  echo
fi
if [ "${#DEMO_PASSWORD}" -lt 8 ]; then echo "Please use at least 8 characters."; exit 1; fi
export DEMO_PASSWORD
bash mvnw spring-boot:run -Dspring-boot.run.profiles=demo
