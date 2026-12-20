#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/dist"
exec java -jar YSL.jar "$@"

