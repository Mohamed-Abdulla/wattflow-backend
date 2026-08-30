# Wattflow Authentication and Security

This document explains the security architecture implemented in Wattflow and the reasoning behind it. It is intended as
a learning guide as well as an operational reference.

## The core distinction: identity, authentication, and authorization

**Identity** answers “which account is this?”. Keycloak assigns an immutable subject identifier (`sub`). Wattflow stores
that identifier as `identity_subject` alongside its own profile ID.

**Authentication** answers “how did the caller prove it owns that identity?”. Keycloak performs password authentication,
email verification, MFA, session management, and recovery. Wattflow never receives or stores passwords.

**Authorization** answers “what may this authenticated identity do?”. Wattflow services make this decision using
validated JWT roles/scopes plus domain ownership. A valid login does not automatically grant access to every resource.

## Why Keycloak is separate from user-service

Keycloak is an Identity Provider (IdP). It is designed to manage credentials, OIDC flows, signing keys, MFA, sessions,
and account recovery. `user-service` is a business service that owns Wattflow profile data and preferences.

Keeping them separate prevents password logic from spreading into business services, allows identity infrastructure to
scale independently, and avoids duplicating credential state. The local user record links to Keycloak through the
immutable `sub` claim; email is not used as the identity key because it can change.

## Why the web BFF exists

The web BFF is a Backend-for-Frontend. A browser receives only an opaque `wattflow_session` cookie. OAuth access and
refresh tokens are kept in Redis-backed server sessions. This reduces token exposure in browser storage and gives the
server control over refresh, logout, session expiry, and downstream token forwarding.

The BFF is not another identity provider. It redirects to Keycloak and performs the authorization-code exchange.
Keycloak remains the system that authenticates the user.

The BFF must proxy only an explicit allowlist of downstream services. It must never become an arbitrary URL proxy, and
it forwards only the access token—not the ID token—to resource services.

## OIDC flow used by the web application

1. The browser calls `/api/v1/auth/login`.
2. The BFF redirects the browser to Keycloak’s authorization endpoint.
3. Keycloak authenticates the user and returns a short-lived authorization code.
4. The BFF exchanges that code server-side using its confidential client credentials.
5. Tokens are stored in the Redis session.
6. The browser receives a rotated, opaque, `HttpOnly`, `Secure` session cookie.
7. The BFF retrieves the access token and calls Wattflow services with `Authorization: Bearer`.

The authorization code is short-lived and single-use. PKCE binds the code exchange to the initiating client flow. The
client secret stays in the BFF environment/secret manager.

## Cookie and CSRF security

Cookies are automatically attached by browsers, which creates CSRF risk for state-changing requests. The BFF therefore
uses a synchronizer token pattern: it issues a readable `XSRF-TOKEN` cookie and requires the browser to copy that value
into `X-CSRF-TOKEN` for POST, PUT, PATCH, and DELETE requests.

The authentication session cookie is `HttpOnly`, so JavaScript cannot read it. The CSRF token is intentionally readable
by same-origin JavaScript. `SameSite` reduces cross-site cookie sending but is not a replacement for CSRF validation.

## JWT validation

An access token is a signed statement, not proof merely because it is present. Every resource service validates:

- signature using Keycloak JWKS;
- issuer (`iss`), preventing tokens from another realm or IdP;
- audience (`aud`), preventing a token intended for another API from being reused;
- `exp` and `nbf` timestamps;
- signing key ID (`kid`) during key rotation;
- required scopes and roles.

Spring Security performs signature and standard claim validation through `issuer-uri` discovery. The explicit audience
validator is added because issuer validation alone does not prove the token was intended for Wattflow APIs. Services
remain secure if Kong is bypassed internally.

## Kong's role

Kong is the edge boundary: TLS termination, routing, rate limiting, CORS, request-size controls, correlation IDs, and
header sanitization. The OSS JWT plugin may add an early rejection check, but it is not the authoritative authorization
layer. Keycloak signing-key rotation must be synchronized if Kong JWT validation is enabled.

Never trust client-supplied `X-User-*` headers. Kong strips them. Resource services use validated JWT claims as the
identity source. Internal identity headers require a trusted network and cryptographic protection.

## Roles versus scopes versus ownership

Roles are broad categories:

- `ADMIN`: administrative operations;
- `USER`: normal Wattflow account operations;
- `DEVELOPER`: controlled sandbox/developer operations;
- `INGESTION_SERVICE`: machine identity only.

Scopes are capabilities such as `device:read`, `device:write`, and `usage:read`. A role is not a replacement for a
capability check.

Ownership is domain authorization. A user with `device:write` may update only a device they own. An administrator may
have a broader policy. This final check belongs in the service that owns the resource, not in Keycloak or Kong.

Machine ingestion is separate from human developer access. The ingestion client receives `ingestion:write` and a machine
identity (`azp=wattflow-ingestion` or `ROLE_INGESTION_SERVICE`), never `ADMIN` or `USER`.

## Token choices

| Caller                | Flow                                  | Token location                |
|-----------------------|---------------------------------------|-------------------------------|
| Web browser           | Authorization Code + PKCE through BFF | Server-side Redis session     |
| Mobile                | Authorization Code + PKCE             | OS secure storage             |
| CLI                   | Device Authorization or PKCE          | Local protected storage       |
| Service               | Client Credentials                    | Process memory/secret manager |
| Local disposable test | Direct Access Grant                   | Development only              |

Direct Access Grant is intentionally restricted to local testing. It makes the client handle a user password and is not
the normal production web flow.

## Operational security

Production must use TLS, secret-manager-backed credentials, private databases, Redis ACLs/TLS, Keycloak administrator
network restrictions, MFA for administrators, audit event export, short access-token lifetimes, refresh-token rotation,
key-rotation drills, backups, and restore tests.

Do not place tokens, passwords, bot credentials, or client secrets in logs, committed realm exports, source code, or CI
output. The committed realm file contains only non-production configuration; local secrets belong in `.env`, and
production secrets belong in a secret manager.

## Current implementation boundary

The repository now contains the Keycloak/Redis/web-BFF foundation, resource-server JWT validation, audience validation,
role mapping, and coarse method authorization. Resource-level ownership must be completed before exposing user-owned
device and usage operations to production traffic. In particular, device creation/update must derive or verify ownership
from the authenticated subject rather than trusting a client-provided numeric `userId`.
