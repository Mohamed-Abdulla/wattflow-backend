# Wattflow Development Setup

This guide is for a new developer setting up the local Wattflow stack. These commands are for local development only. Do
not use the disposable password-grant client, local passwords, or `start-dev` Keycloak mode in staging or production.

## 1. Install prerequisites

Install Docker Desktop with Compose, Java 21, Maven 3.9+, `curl`, `jq`, and Bash.

```bash
docker version
docker compose version
```

## 2. Create local configuration

```bash
cp .env.example .env
```

Replace every `replace-me` value, including `WATTFLOW_TEST_PASSWORD`. `KEYCLOAK_ADMIN_*` is used only for first-time
bootstrap. `KEYCLOAK_PERMANENT_ADMIN_*` is the administrator created and retained by the setup script.
`WATTFLOW_TEST_PASSWORD` is only for disposable local test users. Never commit `.env` or paste its values into logs.

## 3. Start the stack

```bash
docker compose up -d --build
docker compose ps
```

The first start initializes databases, Kafka, InfluxDB, Keycloak, Redis, the BFF, and Kong. Keycloak needs PostgreSQL,
the BFF needs Redis and Keycloak, and Kong needs its upstream services.

## 4. Configure Keycloak and remove the temporary admin

```bash
# Optional if WATTFLOW_TEST_PASSWORD is already set in .env.
export WATTFLOW_TEST_PASSWORD='choose-a-local-only-password'
./scripts/bootstrap-keycloak-dev.sh
```

The script creates or updates `platform-admin`, grants it the master realm `admin` role, verifies it can log in, deletes
only the configured bootstrap username, and provisions disposable `admin`, `user`, and `developer` accounts in the
`wattflow` realm. It is safe to rerun after the first successful setup.

## 5. Run the complete API smoke test

```bash
./test_api.sh
```

The test checks Keycloak discovery and token issuance, rejects unauthenticated calls, creates or reuses the
identity-mapped test profile, creates an owned device, verifies ownership reads, tests developer ingestion scope, and
queries usage through Kong. It derives the test profile email from the user token subject and creates a new device per
run.

## 6. Test browser login

Open `http://localhost:8000/api/v1/auth/login`. Keycloak authenticates the browser, while the BFF exchanges the
authorization code and stores OAuth state in Redis. The browser receives only the opaque `wattflow_session` cookie.

Useful routes are `/api/v1/auth/login`, `/api/v1/auth/signup`, `/api/v1/auth/forgot-password`, `/api/v1/auth/me`,
`/api/v1/auth/csrf`, and `/api/v1/auth/logout`.

## 7. Troubleshooting

```bash
docker compose logs --tail=150 keycloak web-bff redis
```

Keycloak 26 requires a complete hostname URL such as `http://localhost:8091`. If an account is not fully set up, rerun
the bootstrap script because the local profile requires first and last names. If Redis is unhealthy, confirm
`REDIS_PASSWORD` exists in `.env`; the server and health check must use the same value. If realm JSON changes, remember
that imports use `IGNORE_EXISTING`; apply existing-realm changes through Keycloak administration or recreate only
intentionally disposable local volumes.
