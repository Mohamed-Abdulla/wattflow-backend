# Usage Service (`usage-service`)

A high-performance timeseries analytics service responsible for consuming telemetry from Kafka and persisting it into
InfluxDB.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **Apache Kafka Consumer**: Subscribed to the `energy-usage` topic.
* **InfluxDB Timeseries DB**: Direct connection for writing points (`energy_usage`) and executing Flux queries.
* **Flux Querying**: Exposes historical API query lookups with input regex sanitization against Flux injection.

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Exposed via Kong Gateway at `/usage-service/v3/api-docs`).
* **Base Path**: `/api/v1/usage`

## 🔒 Security Configuration

This service operates as an **OAuth2 Resource Server** validating Keycloak-issued Bearer JWTs:

* **Issuer Verification**: `KEYCLOAK_ISSUER_URI` (`http://localhost:8091/realms/wattflow`).
* **Signature & JWKS**: Validated against Keycloak public keys via `KEYCLOAK_JWK_SET_URI`.
* **Audience Enforcement**: Required audience `wattflow-api`.
* **Required Scopes & Roles**:
    - `GET /api/v1/usage/device/{deviceId}`: Requires scope `usage:read` and `ROLE_USER` / `ROLE_ADMIN`.

## 📁 Key Packages

* `api/`: REST routing interfaces (`UsageApi`).
* `controller/`: REST controller handling historical queries (`UsageController`).
* `consumer/`: Kafka listener and InfluxDB writer (`TelemetryConsumer`).
* `config/`: Spring Security Resource Server and OpenAPI configuration (`SecurityConfig`, `OpenApiConfig`).
