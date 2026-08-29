#!/usr/bin/env bash
set -euo pipefail

# Creates disposable local users. Never run this against a production realm.
: "${KEYCLOAK_ADMIN_USERNAME:?Set KEYCLOAK_ADMIN_USERNAME}"
: "${KEYCLOAK_ADMIN_PASSWORD:?Set KEYCLOAK_ADMIN_PASSWORD}"
: "${WATTFLOW_TEST_PASSWORD:?Set WATTFLOW_TEST_PASSWORD}"

kc=(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh)
"${kc[@]}" config credentials --server http://localhost:8080 --realm master \
  --user "$KEYCLOAK_ADMIN_USERNAME" --password "$KEYCLOAK_ADMIN_PASSWORD"

for spec in \
  "admin admin@wattflow.local ADMIN" \
  "user user@wattflow.local USER" \
  "developer developer@wattflow.local DEVELOPER"; do
  read -r username email role <<< "$spec"
  "${kc[@]}" create users -r wattflow -s username="$username" -s email="$email" -s enabled=true -s emailVerified=true || true
  "${kc[@]}" set-password -r wattflow --username "$username" --new-password "$WATTFLOW_TEST_PASSWORD" --temporary=false
  "${kc[@]}" add-roles -r wattflow --uusername "$username" --rolename "$role"
done

echo "Created/updated disposable local users. Use scripts/get_token.sh with WATTFLOW_TEST_PASSWORD."
