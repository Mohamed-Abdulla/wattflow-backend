# User Service (`user-service`)

A core microservice responsible for managing user profiles, account thresholds, and configuration details.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **MySQL Database**: Storage backend for user entities.
* **Flyway Migrations**: Auto-versions schema on startup (`V1__user_table.sql`, `V5__add_identity_subject.sql`).
* **gRPC Server (Port 9090)**: Provides high-speed inter-service RPC verification for other microservices (such as
  validating user ID existence when registering devices). Requires JWT Bearer token propagation over gRPC headers.

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Exposed via Kong Gateway at `/user-service/v3/api-docs`).
* **Base Path**: `/api/v1/user`

## 🔒 Security Configuration

This service operates as an **OAuth2 Resource Server** validating Keycloak-issued Bearer JWTs:

* **Issuer Verification**: `KEYCLOAK_ISSUER_URI` (`http://localhost:8091/realms/wattflow`).
* **Signature & JWKS**: Validated against Keycloak public keys via `KEYCLOAK_JWK_SET_URI`.
* **Audience Enforcement**: Required audience `wattflow-api`.
* **Required Scopes & Roles**:
    - `GET /api/v1/user/{id}`: Requires scope `user:read` (or `user:manage`) and `ROLE_USER` / `ROLE_ADMIN`. Ensures
      callers can only access their own profile unless `ROLE_ADMIN`.
    - `GET /api/v1/user`: Requires scope `user:manage` and `ROLE_ADMIN`.
    - `POST /api/v1/user`: Requires `ROLE_USER` / `ROLE_ADMIN` and scope `user:manage` or `user:read`. Automatically
      maps user's Keycloak `sub` claim to `identitySubject`.
    - `PUT /api/v1/user/{id}`: Requires scope `user:manage` and matching user ownership or `ROLE_ADMIN`.
    - `DELETE /api/v1/user/{id}`: Requires scope `user:manage` and `ROLE_ADMIN`.

## 📁 Key Packages

* `api/`: REST OpenAPI routing interfaces.
* `controller/`: REST controllers implementing the API endpoints.
* `dto/`: Jakarta-validated request/response data transfer records (`UserCreateRequest`, `UserResponse`).
* `entity/`: Spring Data JPA User model mappings.
* `repository/`: Spring Data JPA MySQL query definitions (`UserRepository`).
* `security/`: Spring Security resource server configuration (`SecurityConfig`, `SecurityUtils`).
* `grpc/`: gRPC service implementation (`UserGrpcServiceImpl`) validating identity subjects and IDs.
