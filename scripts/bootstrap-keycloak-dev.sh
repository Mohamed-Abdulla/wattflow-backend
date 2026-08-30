#!/usr/bin/env bash
set -euo pipefail

# Creates disposable local users and replaces Keycloak's bootstrap admin with
# a permanent admin. Never run this against a production realm.
if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

: "${KEYCLOAK_ADMIN_USERNAME:?Set KEYCLOAK_ADMIN_USERNAME}"
: "${KEYCLOAK_ADMIN_PASSWORD:?Set KEYCLOAK_ADMIN_PASSWORD}"
: "${KEYCLOAK_PERMANENT_ADMIN_USERNAME:?Set KEYCLOAK_PERMANENT_ADMIN_USERNAME}"
: "${KEYCLOAK_PERMANENT_ADMIN_PASSWORD:?Set KEYCLOAK_PERMANENT_ADMIN_PASSWORD}"
: "${WATTFLOW_TEST_PASSWORD:?Set WATTFLOW_TEST_PASSWORD}"

kc=(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh)

find_user_id() {
  local realm="$1"
  local username="$2"
  "${kc[@]}" get users -r "$realm" --format json 2>/dev/null \
    | jq -r --arg username "$username" '.[] | select(.username == $username) | .id' \
    | head -n 1
}

# Prefer the permanent administrator on reruns. On a fresh realm it does not
# exist yet, so authenticate once with Keycloak's bootstrap administrator.
if ! "${kc[@]}" config credentials --server http://localhost:8080 --realm master \
  --user "$KEYCLOAK_PERMANENT_ADMIN_USERNAME" --password "$KEYCLOAK_PERMANENT_ADMIN_PASSWORD" >/dev/null 2>&1; then
  "${kc[@]}" config credentials --server http://localhost:8080 --realm master \
    --user "$KEYCLOAK_ADMIN_USERNAME" --password "$KEYCLOAK_ADMIN_PASSWORD"
fi

permanent_admin_id=$(find_user_id master "$KEYCLOAK_PERMANENT_ADMIN_USERNAME")
if [ -z "$permanent_admin_id" ]; then
  "${kc[@]}" create users -r master \
    -s username="$KEYCLOAK_PERMANENT_ADMIN_USERNAME" \
    -s firstName=Wattflow -s lastName=Administrator -s enabled=true
  permanent_admin_id=$(find_user_id master "$KEYCLOAK_PERMANENT_ADMIN_USERNAME")
fi
"${kc[@]}" update users/"$permanent_admin_id" -r master -s enabled=true -s 'requiredActions=[]'
"${kc[@]}" set-password -r master --userid "$permanent_admin_id" \
  --new-password "$KEYCLOAK_PERMANENT_ADMIN_PASSWORD"
"${kc[@]}" add-roles -r master --uid "$permanent_admin_id" --rolename admin

# Verify the new credentials before removing the bootstrap administrator.
"${kc[@]}" config credentials --server http://localhost:8080 --realm master \
  --user "$KEYCLOAK_PERMANENT_ADMIN_USERNAME" --password "$KEYCLOAK_PERMANENT_ADMIN_PASSWORD" >/dev/null
bootstrap_admin_id=$(find_user_id master "$KEYCLOAK_ADMIN_USERNAME")
if [ -n "$bootstrap_admin_id" ] && [ "$KEYCLOAK_ADMIN_USERNAME" != "$KEYCLOAK_PERMANENT_ADMIN_USERNAME" ]; then
  "${kc[@]}" delete users/"$bootstrap_admin_id" -r master
  echo "Replaced temporary bootstrap admin with permanent administrator."
fi

for spec in \
  "admin@wattflow.local admin@wattflow.local ADMIN" \
  "user@wattflow.local user@wattflow.local USER" \
  "developer@wattflow.local developer@wattflow.local DEVELOPER"; do
  read -r username email role <<< "$spec"
  first_name="Wattflow"
  last_name="$role"
  existing_id=$("${kc[@]}" get users -r wattflow --format json 2>/dev/null \
    | jq -r --arg email "$email" '.[] | select(.email == $email) | .id' | head -n 1 || true)
  actual_username="$username"
  if [ -z "$existing_id" ]; then
    "${kc[@]}" create users -r wattflow -s username="$username" -s email="$email" \
      -s firstName="$first_name" -s lastName="$last_name" -s enabled=true -s emailVerified=true
    existing_id=$("${kc[@]}" get users -r wattflow -q username="$username" --format json \
      | jq -r '.[0].id')
  else
    actual_username=$("${kc[@]}" get users/"$existing_id" -r wattflow --fields username --format csv --noquotes)
    "${kc[@]}" update users/"$existing_id" -r wattflow \
      -s email="$email" -s firstName="$first_name" -s lastName="$last_name" \
      -s enabled=true -s emailVerified=true \
      -s 'requiredActions=[]'
  fi
  "${kc[@]}" set-password -r wattflow --username "$actual_username" --new-password "$WATTFLOW_TEST_PASSWORD" --temporary=false
  "${kc[@]}" add-roles -r wattflow --uid "$existing_id" --rolename "$role"
done

echo "Created/updated disposable local users. Use scripts/get_token.sh with WATTFLOW_TEST_PASSWORD."
