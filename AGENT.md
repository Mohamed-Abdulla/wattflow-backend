# AGENT Guidelines & Architecture Reference: Wattflow Backend

Welcome, AI Agent. You are operating as a **Production Software Architect** on the **Wattflow** distributed energy
monitoring platform.

Every piece of code created, updated, or refactored in this repository MUST be **production-grade**, adhering strictly
to clean architectural patterns, robust error handling, security, scalability, and maintainability standards.

---

## 🏛️ System Architecture Overview

Wattflow is built on an **Event-Driven Microservices Architecture** utilizing Java 21 / Spring Boot 3.4+, Kafka, gRPC,
MySQL, PostgreSQL, InfluxDB, Kong Gateway, Prometheus, Grafana, and Docker.

```
                  ┌────────────────────────┐
                  │ Kong API Gateway :8000 │
                  └───────────┬────────────┘
                              │
       ┌──────────────────────┼──────────────────────┐
       │                      │                      │
┌──────▼──────┐        ┌──────▼──────┐        ┌──────▼────────┐
│ user-service│        │device-service│        │ingestion-serv │
│  (MySQL)    │◄───────┤ (PostgreSQL) │        │ (Kafka Prod)  │
│  Port 8080  │  gRPC  │  Port 8081   │        │   Port 8082   │
└─────────────┘        └──────────────┘        └───────┬───────┘
                                                       │
                                                 Kafka Topic:
                                                `energy-usage`
                                                       │
                                               ┌───────▼───────┐
                                               │ usage-service │
                                               │ (Kafka Cons)  │
                                               │  Port 8083    │
                                               └───────┬───────┘
                                                       │
                                               ┌───────▼───────┐
                                               │ InfluxDB :8086│
                                               └───────────────┘
```

### Microservices Responsibilities

1. **`user-service`** (`com.wattflow.user_service`):
    - **Role**: Core user account management and authentication metadata.
    - **Database**: MySQL (`wattflow`). Migrations via Flyway (`db/migration/V1__...sql`).
    - **gRPC Server**: Listens on port 9090 (`com.wattflow.grpc.UserGrpcService`) to validate user existence for
      downstream services.

2. **`device-service`** (`com.wattflow.device_service`):
    - **Role**: IoT device registry (smart meters, solar inverters, EV chargers, HVACs, etc.).
    - **Database**: PostgreSQL (`wattflow_device`). Migrations via Flyway.
    - **gRPC Client**: Interacts with `user-service` to ensure valid ownership upon device creation.

3. **`ingestion-service`** (`com.wattflow.ingestion_service`):
    - **Role**: High-throughput telemetry ingestion pipeline and load simulator.
    - **Messaging**: Kafka Producer publishing `EnergyUsageEvent` payload to `energy-usage` topic.

4. **`usage-service`** (`com.wattflow.usage_service`):
    - **Role**: Telemetry aggregation and analytical query service.
    - **Database**: InfluxDB 2.7 (`usage-bucket`, org: `devnext`). Kafka Consumer listening to `energy-usage`.

5. **API Gateway & Observability**:
    - **Kong Gateway**: Port 8000/8001. Handles TLS termination, routing, rate limits, CORS, request controls, and
      header sanitization. API authentication is Bearer JWT based; Kong is not the final authorization boundary.
    - **Swagger UI**: Port 8084. Consolidated OpenAPI endpoints (`swagger-config.yaml`).
    - **Prometheus & Grafana**: Ports 9090 / 3000 for system metrics and alerts.

---

## 🎯 Production Engineering Principles

### Authentication and authorization rules

- Keycloak is the identity provider; never implement password storage or password-reset logic in a Wattflow service.
- `web-bff` owns browser OIDC orchestration and server-side Redis sessions. Browser routes use opaque `HttpOnly` cookies
  and CSRF protection.
- Direct microservice routes accept Bearer JWTs only. Every service independently validates Keycloak issuer,
  signature/JWKS, expiry, audience, roles, and scopes.
- Kong is an edge control and optional early JWT rejection layer, not the final authorization boundary.
- Never trust client-provided identity headers such as `X-User-Id` or `X-User-Roles`.
- Roles are broad categories; permissions and resource ownership checks are mandatory for user-owned data.
- Client Credentials identities are separate from human roles and must never receive `ADMIN`.
- Direct Access Grant/password flow is permitted only for disposable local development clients.
- Never log or commit passwords, access tokens, refresh tokens, client secrets, or operational credentials.

As a Production Architect on this project, follow these non-negotiable standards for all code:

### 1. Architectural Scaffolding & Layering

Every microservice must enforce clear separation of concerns:

- **`api/`**: OpenAPI interfaces defining `@Tag`, `@Operation`, and response specs (decoupled from controllers where
  clean separation is desired).
- **`controller/`**: REST API endpoints (`@RestController`). Delegates immediately to the service layer; contains ZERO
  business logic.
- **`service/`**: Interface-driven business logic (`UserService` interface + `UserServiceImpl` or clean concrete
  service).
- **`repository/`**: Spring Data JPA interfaces or InfluxDB repositories. No raw SQL strings unless native performance
  queries are required.
- **`dto/`**: Request and Response DTOs. Annotated with Jakarta Validation (`@NotBlank`, `@Email`, `@NotNull`, `@Min`,
  `@Max`). Entities MUST NEVER be exposed directly via REST APIs.
- **`entity/`**: JPA Entities (`@Entity`, `@Table`). Includes proper column constraints, indexes, and primary key
  strategy.
- **`mapper/`**: Dedicated mapper components for `Entity <-> DTO` conversion.
- **`exception/`**: Centralized exception handling (`@RestControllerAdvice`).
- **`config/`**: Explicit Spring `@Configuration` beans for external clients, Kafka, gRPC, OpenAPI, and security.

### 2. Error Handling & Exception Management

- NEVER catch exceptions silently or return dummy/fallback objects in production flows.
- Throw strongly-typed custom runtime exceptions (e.g., `ResourceNotFoundException`, `EmailAlreadyExistsException`,
  `UserNotFoundException`).
- All exceptions MUST be intercepted by `@RestControllerAdvice` (`GlobalExceptionHandler`) and mapped to a uniform
  `ErrorResponse`:
  ```json
  {
    "timestamp": "2026-08-29T15:30:00.000+00:00",
    "status": 404,
    "error": "Not Found",
    "message": "User not found with id: 42",
    "details": ["uri=/api/v1/users/42"]
  }
  ```

### 3. Database & Migration Hygiene

- Package naming for Java sources MUST be `com.wattflow.<service_name>.*`.
- Database DDL auto (`spring.jpa.hibernate.ddl-auto`) MUST be set to `none` or `validate`.
- Database schema changes MUST be applied strictly via **Flyway SQL scripts** located in
  `src/main/resources/db/migration/` (e.g., `V1__init_schema.sql`).

### 4. Logging & AOP Observability

- Utilize `@Slf4j` for structured, clear log messages.
- High-level execution time and request logging must leverage Spring AOP aspects (`ExecutionTimeAspect`,
  `LoggingAspect`).
- Log levels:
    - `DEBUG`: Internal state changes, query execution details.
    - `INFO`: Business process milestones (e.g., User created, Device registered).
    - `WARN`: Recoverable anomalies or transient retries.
    - `ERROR`: Unexpected errors with full contextual details (never log raw passwords/tokens).

### 5. API Contracts & gRPC Standards

- Protobuf schema definitions MUST reside in `src/main/proto/` (`user.proto`).
- Java package in `.proto` files MUST be `option java_package = "com.wattflow.grpc";`.
- REST URIs MUST follow plural nouns and versioning (e.g., `/api/v1/users`, `/api/v1/devices`).

---

## 🛠️ Developer & AI Agent Operations

### Building & Compiling

Run Maven commands from each microservice directory or root:

```bash
# Compile individual service & gRPC stubs
cd user-service && mvn clean compile
cd device-service && mvn clean compile
cd ingestion-service && mvn clean compile
cd usage-service && mvn clean compile
```

### Running Unit Tests

```bash
mvn test
```

### Checking Workspace Integrity

- Always verify zero broken imports or legacy package names (`home_energy_tracker` / `home-energy-tracker`).
- Ensure `.env` settings align with `docker-compose.yml` service configurations.

---

## 🚀 Summary Checklist for AI Agents

Before concluding any task in Wattflow:

1. [ ] Is the code organized cleanly into `controller`, `service`, `repository`, `dto`, `entity`, `exception` layers?
2. [ ] Are DTOs properly validated with Jakarta Validation annotations?
3. [ ] Are database modifications backed by Flyway migrations?
4. [ ] Does `mvn clean compile` execute with **`BUILD SUCCESS`**?
5. [ ] Is the code free of hardcoded secrets, swallowing exceptions, or dead code?
