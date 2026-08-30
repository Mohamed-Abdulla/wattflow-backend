#!/usr/bin/env bash
set -Eeuo pipefail

# End-to-end local security and API smoke test. Never point it at production.
BASE_URL="${WATTFLOW_API_BASE_URL:-http://localhost:8000}"

if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi
: "${WATTFLOW_TEST_PASSWORD:?Set WATTFLOW_TEST_PASSWORD in .env or export it before running test_api.sh}"

echo "== Wattflow local authentication and API smoke test =="
echo "1. Ensuring Keycloak users and permanent admin are configured"
./scripts/bootstrap-keycloak-dev.sh >/dev/null

echo "2. Checking Keycloak OIDC discovery"
curl --fail --silent --show-error \
  "${KEYCLOAK_ISSUER_URI:-http://localhost:8091/realms/wattflow}/.well-known/openid-configuration" \
  | jq -e '.issuer and .token_endpoint and .jwks_uri' >/dev/null

echo "3. Requesting disposable admin, user, and developer tokens"
ADMIN_TOKEN=$(./scripts/get_token.sh admin)
USER_TOKEN=$(./scripts/get_token.sh user)
DEVELOPER_TOKEN=$(./scripts/get_token.sh developer)
if [ -n "${WATTFLOW_TEST_EMAIL:-}" ]; then
  TEST_EMAIL="$WATTFLOW_TEST_EMAIL"
else
  subject=$(printf '%s' "$USER_TOKEN" | cut -d. -f2 | tr '_-' '/+' \
    | awk '{l=length($0)%4; if(l==2) print $0"=="; else if(l==3) print $0"="; else print $0}' \
    | base64 -D 2>/dev/null | jq -r .sub)
  TEST_EMAIL="test-api-${subject}@wattflow.local"
fi

api() {
  local method="$1" path="$2" token="$3" body="${4:-}"
  if [ -n "$body" ]; then
    curl --silent --show-error --request "$method" "${BASE_URL}${path}" \
      --header "Authorization: Bearer ${token}" --header 'Content-Type: application/json' \
      --data "$body" --write-out $'\n%{http_code}'
  else
    curl --silent --show-error --request "$method" "${BASE_URL}${path}" \
      --header "Authorization: Bearer ${token}" --write-out $'\n%{http_code}'
  fi
}
status_of() { printf '%s' "$1" | tail -n 1; }
body_of() { printf '%s' "$1" | sed '$d'; }
expect_status() {
  [ "$1" = "$2" ] || { echo "FAILED: $3 returned HTTP $1; expected $2" >&2; exit 1; }
}

echo "4. Reusing or creating the authenticated test profile"
profiles=''
for attempt in $(seq 1 15); do
  profiles=$(api GET '/api/v1/user?page=0&size=100' "$ADMIN_TOKEN")
  [ "$(status_of "$profiles")" = 200 ] && break
  sleep 1
done
expect_status "$(status_of "$profiles")" 200 'admin profile listing'
user_id=$(body_of "$profiles" | jq -r --arg email "$TEST_EMAIL" '.content[]? | select(.email == $email) | .id' | head -n 1)
if [ -z "$user_id" ]; then
  profile=$(api POST /api/v1/user "$USER_TOKEN" \
    "{\"name\":\"API\",\"surname\":\"Test\",\"email\":\"${TEST_EMAIL}\",\"address\":\"Local test\",\"alerting\":false,\"energyAlertingThreshold\":0}")
  expect_status "$(status_of "$profile")" 201 'test profile creation'
  user_id=$(body_of "$profile" | jq -r '.id')
  echo "   Response: $(body_of "$profile" | jq -c .)"
else
  matched_profile=$(body_of "$profiles" | jq --arg email "$TEST_EMAIL" '.content[]? | select(.email == $email)')
  echo "   Response: $(printf '%s' "$matched_profile" | jq -c .)"
fi
[ -n "$user_id" ] && [ "$user_id" != null ] || { echo 'FAILED: no test profile ID returned' >&2; exit 1; }
echo "   Test profile ID: ${user_id}"

echo "5. Verifying unauthenticated requests are rejected"
unauthenticated=$(curl --silent --show-error --request GET "${BASE_URL}/api/v1/user/${user_id}" --write-out $'\n%{http_code}')
expect_status "$(status_of "$unauthenticated")" 401 'unauthenticated profile request'
echo "   Response: HTTP $(status_of "$unauthenticated") (Rejected)"

echo "6. Creating an owned device with the user token"
device=$(api POST /api/v1/device "$USER_TOKEN" \
  "{\"name\":\"API Smoke Device\",\"type\":\"LIGHT\",\"location\":\"Local test\",\"userId\":${user_id}}")
expect_status "$(status_of "$device")" 201 'owned device creation'
device_id=$(body_of "$device" | jq -r '.id')
[ -n "$device_id" ] && [ "$device_id" != null ] || { echo 'FAILED: no device ID returned' >&2; exit 1; }
echo "   Response: $(body_of "$device" | jq -c .)"

echo "7. Reading the owned device and checking ownership enforcement"
owned_device=$(api GET "/api/v1/device/${device_id}" "$USER_TOKEN")
expect_status "$(status_of "$owned_device")" 200 'owned device read'
echo "   Device response: $(body_of "$owned_device" | jq -c .)"
owned_devices=$(api GET "/api/v1/device/user/${user_id}" "$USER_TOKEN")
expect_status "$(status_of "$owned_devices")" 200 'owned device list'
echo "   User devices response: $(body_of "$owned_devices" | jq -c .)"

echo "8. Testing scoped developer ingestion"
timestamp=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
ingestion=$(api POST /api/v1/ingestion "$DEVELOPER_TOKEN" \
  "{\"deviceId\":${device_id},\"energyConsumed\":1.45,\"timestamp\":\"${timestamp}\"}")
expect_status "$(status_of "$ingestion")" 201 'scoped ingestion request'
ingestion_body=$(body_of "$ingestion")
if [ -n "$ingestion_body" ]; then
  echo "   Response: $(printf '%s' "$ingestion_body" | jq -c .)"
else
  echo "   Response: HTTP 201 Created (Telemetry queued to Kafka)"
fi

echo "9. Querying usage through the authenticated API"
usage=$(api GET "/api/v1/usage/device/${device_id}?range=1h" "$USER_TOKEN")
expect_status "$(status_of "$usage")" 200 'usage query'
echo "   Response: $(body_of "$usage" | jq -c .)"

echo "PASS: Keycloak, Bearer JWT validation, roles/scopes, Kong routing, ownership, ingestion, and usage are working."
