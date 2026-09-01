# Device Service (`device-service`)

A core microservice responsible for registering, managing, and tracking smart energy IoT devices.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **PostgreSQL Database**: Storage backend for IoT device entities.
* **Flyway Migrations**: Auto-versions schema on startup (`V1__device_table.sql`).
* **gRPC Client**: Interacts with `user-service:9090` to verify user existence before device creation. Uses
  `BearerTokenAuthenticationInterceptor` to forward caller JWT Bearer tokens over gRPC.

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Exposed via Kong Gateway at `/device-service/v3/api-docs`).
* **Base Path**: `/api/v1/device`

## 🔒 Security Configuration

This service operates as an **OAuth2 Resource Server** validating Keycloak-issued Bearer JWTs:

* **Issuer Verification**: `KEYCLOAK_ISSUER_URI` (`http://localhost:8091/realms/wattflow`).
* **Signature & JWKS**: Validated against Keycloak public keys via `KEYCLOAK_JWK_SET_URI`.
* **Audience Enforcement**: Required audience `wattflow-api`.
* **Required Scopes & Roles**:
  - `POST /api/v1/device`: Requires scope `device:write` and `ROLE_USER` / `ROLE_ADMIN`. Resolves owner ID from token
    `sub` claim or verifies user existence via gRPC.
  - `GET /api/v1/device/{id}`: Requires scope `device:read` and ownership or `ROLE_ADMIN`.
  - `GET /api/v1/device/user/{userId}`: Requires scope `device:read` and ownership or `ROLE_ADMIN`.
  - `GET /api/v1/device`: Requires scope `device:read` and `ROLE_ADMIN`.
  - `PUT /api/v1/device/{id}`: Requires scope `device:write` and device ownership or `ROLE_ADMIN`.
  - `DELETE /api/v1/device/{id}`: Requires scope `device:write` and device ownership or `ROLE_ADMIN`.

## 📁 Key Packages

* `api/`: REST OpenAPI routing interfaces.
* `controller/`: REST controllers implementing the API endpoints (`DeviceController`).
* `dto/`: Jakarta-validated request/response data transfer records (`DeviceCreateRequest`, `DeviceResponse`).
* `entity/`: Spring Data JPA Device model mappings.
* `repository/`: Spring Data JPA PostgreSQL query definitions.
* `security/`: Spring Security resource server configuration (`SecurityConfig`, `SecurityUtils`).
* `grpc/`: gRPC client (`UserGrpcClient`) with `BearerTokenAuthenticationInterceptor`.
