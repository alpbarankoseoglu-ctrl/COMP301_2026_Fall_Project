#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
if [ -e .env ]; then echo "Keeping existing .env"; exit 0; fi
umask 077
while IFS='=' read -r key rest; do
  printf '%s=%s\n' "$key" "$(openssl rand -hex 32)"
done <.env.example > .env
