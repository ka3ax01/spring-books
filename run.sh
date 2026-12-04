#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/scripts/env.sh"
exec ./mvnw spring-boot:run "$@"
