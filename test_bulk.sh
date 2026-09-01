#!/usr/bin/env bash
set -Eeuo pipefail

# Wattflow Bulk Seeding & Load Test Script
# Authenticates as ADMIN via Keycloak, creates Users and Devices per user.

BASE_URL="${WATTFLOW_API_BASE_URL:-http://localhost:8000}"
NUM_USERS="${1:-100}"
DEVICES_PER_USER="${2:-5}"

if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

: "${WATTFLOW_TEST_PASSWORD:?Set WATTFLOW_TEST_PASSWORD in .env or export it before running test_bulk.sh}"

echo "============================================================"
echo "⚡ Wattflow Bulk Data Seeding & Load Test"
echo "   Target: ${BASE_URL}"
echo "   Users to create: ${NUM_USERS}"
echo "   Devices per user: ${DEVICES_PER_USER} (Total: $((NUM_USERS * DEVICES_PER_USER)))"
echo "============================================================"

# 1. Authenticate as Admin
echo "🔑 Requesting Admin Bearer Token from Keycloak..."
ADMIN_TOKEN=$(./scripts/get_token.sh admin)

if [ -z "$ADMIN_TOKEN" ] || [ "$ADMIN_TOKEN" = "null" ]; then
  echo "❌ FAILED: Failed to obtain Admin Bearer JWT" >&2
  exit 1
fi
echo "✅ Admin authenticated successfully."
echo ""

START_TIME=$(date +%s)
SUCCESSFUL_USERS=0
SUCCESSFUL_DEVICES=0

DEVICE_TYPES=("SPEAKER" "CAMERA" "THERMOSTAT" "LIGHT" "LOCK")

# Helper function to post with automatic rate-limit (HTTP 429) retry
post_with_retry() {
  local url="$1"
  local data="$2"
  local max_retries=5
  local retry_count=0
  local response=""
  local http_code=""

  while [ "$retry_count" -lt "$max_retries" ]; do
    response=$(curl --silent --show-error --request POST "$url" \
      --header "Authorization: Bearer ${ADMIN_TOKEN}" \
      --header 'Content-Type: application/json' \
      --data "$data" \
      --write-out $'\n%{http_code}')

    http_code=$(printf '%s' "$response" | tail -n 1)
    if [ "$http_code" = "429" ]; then
      retry_count=$((retry_count + 1))
      sleep_time=$((retry_count * 2))
      sleep "$sleep_time"
    else
      break
    fi
  done
  printf '%s' "$response"
}

echo "🚀 Starting bulk creation..."

for i in $(seq 1 "$NUM_USERS"); do
  EMAIL="bulk-user-${i}-${START_TIME}@wattflow.local"
  
  # Create User
  USER_DATA="{\"name\":\"BulkUser_${i}\",\"surname\":\"Test\",\"email\":\"${EMAIL}\",\"address\":\"Grid Sector ${i}\",\"alerting\":false,\"energyAlertingThreshold\":100.0}"
  USER_RESPONSE=$(post_with_retry "${BASE_URL}/api/v1/user" "$USER_DATA")

  HTTP_CODE=$(printf '%s' "$USER_RESPONSE" | tail -n 1)
  BODY=$(printf '%s' "$USER_RESPONSE" | sed '$d')

  if [ "$HTTP_CODE" != "201" ]; then
    echo "⚠️ Failed to create user ${i} (HTTP ${HTTP_CODE}): ${BODY}" >&2
    continue
  fi

  USER_ID=$(printf '%s' "$BODY" | jq -r '.id // empty')
  if [ -z "$USER_ID" ]; then
    echo "⚠️ User ${i} created but no ID returned" >&2
    continue
  fi

  SUCCESSFUL_USERS=$((SUCCESSFUL_USERS + 1))

  # Create Devices for this User
  for d in $(seq 1 "$DEVICES_PER_USER"); do
    DEV_TYPE="${DEVICE_TYPES[$(( (d - 1) % ${#DEVICE_TYPES[@]} ))]}"
    DEV_NAME="Bulk Device ${d} (User ${USER_ID})"
    DEV_DATA="{\"name\":\"${DEV_NAME}\",\"type\":\"${DEV_TYPE}\",\"location\":\"Building ${i}, Panel ${d}\",\"userId\":${USER_ID}}"

    DEV_RESPONSE=$(post_with_retry "${BASE_URL}/api/v1/device" "$DEV_DATA")
    DEV_HTTP_CODE=$(printf '%s' "$DEV_RESPONSE" | tail -n 1)
    if [ "$DEV_HTTP_CODE" = "201" ]; then
      SUCCESSFUL_DEVICES=$((SUCCESSFUL_DEVICES + 1))
    else
      echo "⚠️ Failed to create device ${d} for user ${USER_ID} (HTTP ${DEV_HTTP_CODE})" >&2
    fi
  done

  if [ $((i % 10)) -eq 0 ] || [ "$i" -eq "$NUM_USERS" ]; then
    ELAPSED=$(($(date +%s) - START_TIME))
    echo "📊 Progress: ${i}/${NUM_USERS} users processed | ${SUCCESSFUL_DEVICES} devices created | Elapsed: ${ELAPSED}s"
  fi
done

END_TIME=$(date +%s)
TOTAL_DURATION=$((END_TIME - START_TIME))

echo ""
echo "============================================================"
echo "🎉 Bulk Seeding Completed in ${TOTAL_DURATION} seconds!"
echo "   Users Created:   ${SUCCESSFUL_USERS} / ${NUM_USERS}"
echo "   Devices Created: ${SUCCESSFUL_DEVICES} / $((NUM_USERS * DEVICES_PER_USER))"
echo "============================================================"
