# Ingestion Service (`ingestion-service`)

A high-performance gateway service built to handle high-frequency REST telemetry inputs and dispatch them to Kafka
topics.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **Apache Kafka Broker Integration**: Serializes telemetry into `EnergyUsageEvent` JSON records and publishes to the
  `energy-usage` topic.
* **HTTP Connection Pooling**: Implements `PoolingHttpClientConnectionManager` on `RestTemplate` to optimize TCP/TLS
  handshake latency in high-frequency client calls.
* **Parallel Data Simulator**: Embedded fixed thread pool executor executing concurrent regional grid concentrator
  pushes. Bundles and sends data points in a single POST request per thread to `/batch` endpoints.

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Exposed via Kong Gateway at `/ingestion-service/v3/api-docs`).
* **Base Path**: `/api/v1/ingestion`

## 🔒 Security Configuration

This service operates as an **OAuth2 Resource Server** validating Keycloak-issued Bearer JWTs:

* **Issuer Verification**: `KEYCLOAK_ISSUER_URI` (`http://localhost:8091/realms/wattflow`).
* **Signature & JWKS**: Validated against Keycloak public keys via `KEYCLOAK_JWK_SET_URI`.
* **Audience Enforcement**: Required audience `wattflow-api`.
* **Required Scopes & Roles**:
    - `POST /api/v1/ingestion`: Requires scope `ingestion:write` and `ROLE_DEVELOPER`, `ROLE_INGESTION_SERVICE`, or
      `ROLE_ADMIN`.
    - `POST /api/v1/ingestion/batch`: Requires scope `ingestion:write` and `ROLE_DEVELOPER`, `ROLE_INGESTION_SERVICE`,
      or `ROLE_ADMIN`.

## 📁 Key Packages

* `api/`: REST routing interfaces (`IngestionApi`).
* `controller/`: Batch and single telemetry endpoint controllers (`IngestionController`).
* `service/`: Kafka publisher services (`KafkaPublisherService`).
* `simulation/`: Fixed thread pool simulator classes (`TelemetrySimulator`).
* `config/`: Spring Security Resource Server and OpenAPI configuration (`SecurityConfig`, `OpenApiConfig`).
