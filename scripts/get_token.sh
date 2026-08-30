#!/usr/bin/env bash
set -euo pipefail

# Development-only helper. Do not enable password grant in staging or production.
if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

: "${KEYCLOAK_TOKEN_URL:=http://localhost:8091/realms/wattflow/protocol/openid-connect/token}"
: "${KEYCLOAK_CLIENT_ID:=wattflow-test-client}"
: "${WATTFLOW_TEST_PASSWORD:?Set WATTFLOW_TEST_PASSWORD; refusing to use a default password}"

if [ -z "${1:-}" ]; then
  echo "Usage: $0 admin|user|developer" >&2
  exit 1
fi
role="$1"
case "$role" in
  admin) username="${WATTFLOW_ADMIN_USERNAME:-admin@wattflow.local}" ;;
  user) username="${WATTFLOW_USER_USERNAME:-user@wattflow.local}" ;;
  developer) username="${WATTFLOW_DEVELOPER_USERNAME:-developer@wattflow.local}" ;;
  *) echo "Unknown role: $role" >&2; exit 2 ;;
esac

curl --fail-with-body --silent --show-error --request POST "$KEYCLOAK_TOKEN_URL" \
  --header 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'grant_type=password' \
  --data-urlencode "client_id=$KEYCLOAK_CLIENT_ID" \
  --data-urlencode 'scope=openid' \
  --data-urlencode "username=$username" \
  --data-urlencode "password=$WATTFLOW_TEST_PASSWORD" \
  | jq -r '.access_token'
