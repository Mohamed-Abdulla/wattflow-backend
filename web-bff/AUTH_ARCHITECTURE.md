# Web-BFF Authentication Architecture & Technical Guide

This document describes the end-to-end authentication and session architecture in `web-bff` (Spring Boot 3 + Spring
Security 6), covering OAuth2 Authorization Code flow, Keycloak OIDC integration, Redis-backed sessions, multi-frontend
handling, CSRF, and RP-Initiated logout.

---

## 1. Architectural Philosophy

The `web-bff` (Backend-For-Frontend) acts as a **Confidential OAuth2 Client**:

- **Zero Tokens in the Browser**: The browser and frontend applications NEVER receive, store, or handle access tokens,
  refresh tokens, or ID tokens.
- **Opaque Session Cookie**: The browser only holds an `HttpOnly`, `SameSite=Lax` session cookie (`wattflow_session`).
- **State in Redis**: Spring Session stores OAuth2 tokens, user claims, and security contexts in Redis, keyed by the
  opaque session ID.
- **Microservice Gateway**: `web-bff` transparently proxies API calls to internal services (`user-service`,
  `device-service`, etc.), injecting the active Bearer token into upstream headers.

```
┌───────────────────────────────────────────────────────────────────────────┐
│                           Browser (Next.js App)                           │
│                     Only holds: wattflow_session cookie                   │
└─────────────────────▲───────────────────────────────┬─────────────────────┘
                      │                               │
             1. /api/v1/auth/login                    │ 4. wattflow_session
             (redirect_after=/dashboard)              │
                      │                               ▼
┌─────────────────────┴─────────────────────────────────────────────────────┐
│                           Kong API Gateway (:8000)                        │
│                 Preserves Host header, routes to web-bff                  │
└─────────────────────▲───────────────────────────────┬─────────────────────┘
                      │                               │
                      │                               ▼
┌─────────────────────┴─────────────────────────────────────────────────────┐
│                       Web-BFF (Spring Boot :8085)                         │
│  - RedirectAwareAuthorizationRequestResolver (captures origin/redirect)   │
│  - RetainingAuthorizationRequestRepository (preserves OAuth2 attributes)  │
│  - FrontendAwareSuccessHandler (redirects back to origin + target path)   │
│  - Stores Access/Refresh/ID tokens in Redis                               │
└─────────────────────▲───────────────────────────────┬─────────────────────┘
                      │                               │
             2. /auth code redirect                   │ 3. POST /token
                      │                               │    (client_secret)
                      ▼                               ▼
┌───────────────────────────────────────────────────────────────────────────┐
│                            Keycloak (:8091)                               │
│                         OIDC Identity Provider                            │
└───────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Core Components & Flow

### A. Login Initiation (`AuthController` & `RedirectAwareAuthorizationRequestResolver`)

1. Frontend redirects the user to `/api/v1/auth/login?redirect_after=/admin/dashboard&origin=http://localhost:3001`.
2. `AuthController.login()` redirects to Spring Security's authorization endpoint `/oauth2/authorization/keycloak` with
   query parameters preserved.
3. `RedirectAwareAuthorizationRequestResolver` intercepts this request:
    - Validates `origin` against `APP_ALLOWED_FRONTEND_HOSTS`. Falls back to `Referer`/`Origin` headers, or default
      origin derived from `APP_OAUTH2_REDIRECT_URI`.
    - Sanitizes `redirect_after` (ensures relative path, prevents `//` and `..` open-redirect exploits).
    - Stores `{ origin, redirect_after }` inside `OAuth2AuthorizationRequest.attributes()`.
    - **Important**: Attributes stay in the session and are **never** transmitted to Keycloak.

### B. Authorization Code Exchange (`RetainingAuthorizationRequestRepository`)

1. User logs in at Keycloak. Keycloak redirects the browser to
   `http://localhost:3001/login/oauth2/code/keycloak?code=...&state=...`.
2. Next.js `proxy.ts` rewrites this callback to Kong -> `web-bff`.
3. Spring Security's `OAuth2LoginAuthenticationFilter` processes the callback:
    - `RetainingAuthorizationRequestRepository` removes the authorization request from the HTTP session (preventing
      replay attacks) and saves it in `request.setAttribute()`.
    - `web-bff` makes a back-channel direct call to Keycloak's token endpoint (`http://keycloak:8080/.../token`)
      exchanging the code and `client_secret` for `access_token`, `refresh_token`, and `id_token`.

### C. Dynamic Frontend Landing (`FrontendAwareSuccessHandler`)

1. `FrontendAwareSuccessHandler` is invoked upon authentication success:
    - Reads `origin` and `redirect_after` from the retained `OAuth2AuthorizationRequest` attributes.
    - Redirects browser to `${origin}${redirect_after}` (e.g. `http://localhost:3001/admin/dashboard`).
    - If missing, safely defaults to the frontend root (`defaultOrigin + "/"`), never exposing internal Keycloak URLs.

### D. RP-Initiated Silent Logout (`AuthController.logout`)

1. User clicks "Sign out" -> `GET /api/v1/auth/logout`.
2. `AuthController.logout()`:
    - Retrieves the user's `id_token` string from
      `((OidcUser) authentication.getPrincipal()).getIdToken().getTokenValue()`.
    - Invalidates the local Spring session in Redis.
    - Sets response `Set-Cookie` with `Max-Age=0` for `wattflow_session` and `XSRF-TOKEN`.
    - Appends `&id_token_hint=<token>` and `&post_logout_redirect_uri=<origin>/` to Keycloak's logout URL (
      `/protocol/openid-connect/logout`).
3. Keycloak validates the `id_token_hint` and terminates the SSO session **silently without prompting confirmation**,
   then redirects back to the frontend root.

---

## 3. Configuration Properties

| Property                                     | Default                                | Purpose                                                                                                       |
|----------------------------------------------|----------------------------------------|---------------------------------------------------------------------------------------------------------------|
| `app.oauth2.redirect-uri`                    | `{baseUrl}/login/oauth2/code/keycloak` | Dynamic OAuth2 callback template. Resolved per frontend request by RedirectAwareAuthorizationRequestResolver. |
| `app.allowed-frontend-hosts`                 | `localhost:3001,localhost:8000`        | Whitelist of `host:port` allowed for multi-app login/logout redirects.                                        |
| `logging.level.org.springframework.security` | `WARN`                                 | Prevents token and credential leakage in production logs.                                                     |
| `server.servlet.session.cookie.name`         | `wattflow_session`                     | Name of the session cookie passed to the client.                                                              |

---

## 4. Multi-App Deployment Model

To connect a new frontend application (e.g. `customer-portal.example.com`):

1. Add `customer-portal.example.com:443` to `APP_ALLOWED_FRONTEND_HOSTS`.
2. Register the callback in Keycloak client `web-bff` under Valid Redirect URIs.
3. Add CORS origin in Kong if client-side fetches are made.
4. **Zero Java code changes are needed in `web-bff`**.
