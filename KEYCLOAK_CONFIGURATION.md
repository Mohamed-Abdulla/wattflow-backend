# Keycloak Configuration Reference

The initial realm source is [`docker/keycloak/realms/wattflow-realm.json`](docker/keycloak/realms/wattflow-realm.json).
Keycloak imports it only when the `wattflow` realm does not already exist.

## Realm

The `wattflow` realm is the security boundary for Wattflow users, clients, roles, scopes, login flows, and signing keys.
It enables registration, password reset, and email verification. `sslRequired: external` permits local HTTP but requires
HTTPS at external deployment boundaries.

Keycloak owns passwords, hashing, login throttling, email verification, MFA, recovery, sessions, and signing keys.
Wattflow stores business profile data in `user-service` and links it to Keycloak’s immutable `sub` claim. Email is not
the identity key because it can change.

## Administrator lifecycle

`KC_BOOTSTRAP_ADMIN_USERNAME` and `KC_BOOTSTRAP_ADMIN_PASSWORD` create a temporary master-realm administrator on a fresh
database. `scripts/bootstrap-keycloak-dev.sh` creates `KEYCLOAK_PERMANENT_ADMIN_USERNAME`, grants the master realm
`admin` role, verifies the permanent credentials, and deletes only the exact bootstrap username.

All script lookups filter validated JSON by exact username. A CLI error string is never accepted as an ID. This prevents
an authentication failure from becoming an accidental delete target.

## Roles

`ADMIN` permits platform administration, `USER` is the normal human role, `DEVELOPER` permits explicitly allowed
developer operations such as local ingestion, and `INGESTION_SERVICE` identifies the machine ingestion account. Roles
are broad categories. Services must still enforce scopes and resource ownership. Machine identities never receive
`ADMIN`.

Human roles are emitted as `realm_access.roles` by the realm-role mapper on the `wattflow-api` scope. Spring Security
maps them to authorities such as `ROLE_USER` and `ROLE_ADMIN`.

## Clients

`web-bff` is confidential. Its secret stays in the BFF environment or secret manager. It uses authorization code flow
with PKCE (`S256`) as an extra security layer against authorization code injection; the browser never receives the
secret.

`wattflow-mobile` is public because a mobile binary cannot keep a secret. It uses authorization code plus PKCE with
`S256`. Production mobile redirect URIs should use claimed HTTPS app/universal links where supported.

`wattflow-test-client` is a public, password-grant client for local CLI and smoke tests only. Direct Access Grants must
be disabled or the client removed before staging and production.

`wattflow-ingestion` is confidential and uses client credentials for machine-to-machine ingestion. Its service account
receives `INGESTION_SERVICE` and `ingestion:write`, not `ADMIN`.

## Scopes and mappers

The `wattflow-api` scope adds the `wattflow-api` audience and maps realm roles into the access token. Permission scopes
are `user:read`, `user:manage`, `device:read`, `device:write`, `ingestion:write`, and `usage:read`.

Spring Security converts the space-separated `scope` claim into authorities such as `SCOPE_device:write`. Controllers
require the required scope and role. The service that owns a resource performs the final ownership decision.

## Claims used by services

- `iss`: must equal the configured Wattflow realm issuer.
- `sub`: stable identity used for profile and ownership mapping.
- `aud`: must contain `wattflow-api`.
- `azp`: identifies the client, including machine clients.
- `realm_access.roles`: broad realm roles.
- `scope`: operation permissions.

Signature validation proves Keycloak issued the token and it was not altered. Issuer validation identifies the trusted
realm. Audience validation prevents a token intended for another API being replayed against Wattflow. Roles, scopes, and
ownership decide authorization.

## External and internal URLs

The browser uses the public issuer, such as `https://auth.example.com/realms/wattflow`. Containers use private
Docker-network URLs such as `http://keycloak:8080/realms/wattflow/protocol/openid-connect/token` for server-to-server
calls.

The BFF uses an explicit client registration so authorization redirects use the external URL while token, user-info, and
JWKS calls use internal URLs. Using `localhost` for discovery inside a container would point back to the BFF container,
not Keycloak.

## Keys and production requirements

Keycloak signs JWTs with realm keys and publishes public keys through JWKS. Services cache public keys and must tolerate
key rotation while old short-lived tokens expire. Never copy private signing keys into application configuration.

Before production, use optimized Keycloak behind HTTPS, private managed PostgreSQL with tested backups, a secret
manager, restricted admin access, administrator MFA, email delivery, brute-force protection, refresh-token rotation,
audit export, TLS for required internal links, exact production redirect URIs, and no password-grant test client.

