# User Service (`user-service`)

A core microservice responsible for managing user profiles, account thresholds, and configuration details.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **MySQL Database**: Storage backend for user entities.
* **Flyway Migrations**: Auto-versions schema on startup (`V1__user_table.sql`).
* **gRPC Server (Port 9090)**: Provides high-speed inter-service RPC verification for other microservices (such as
  validating user ID existence when registering devices).

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Available publicly via Kong Gateway `/user-service/v3/api-docs` with Basic Auth).
* **Base Path**: `/api/v1/user`

## Security

This service is an OAuth2 Resource Server. It validates Keycloak-issued Bearer JWTs, including issuer, signature/JWKS,
expiry, and the `wattflow-api` audience. Keycloak roles are mapped to Spring authorities. Passwords, refresh tokens,
and authentication sessions do not belong in this service.

## 📁 Key Packages

* `api/`: REST OpenAPI routing interfaces.
* `controller/`: REST controllers implementing the API endpoints.
* `dto/`: Jakarta-validated request/response data transfer records (`UserCreateRequest`, `UserResponse`).
* `entity/`: Spring Data JPA User model mappings.
* `repository/`: Spring Data JPA MySQL query definitions.
