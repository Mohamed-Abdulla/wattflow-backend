# Home Energy Tracker - Microservices

A production-ready, highly optimized, and clean Java/Spring Boot microservices architecture designed to monitor and
manage home energy tracking. The repository is configured to demonstrate senior-level software engineering practices.

## 🚀 Services Overview

### 1. User Service (`user-service`)

Responsible for managing user profiles, configurations, and thresholds. It exposes REST APIs, validates payloads,
manages data migrations using Flyway, and performs database actions against a MySQL database.

---

## 🛠️ Technology Stack & Best Practices

- **Java 21 & Spring Boot 4.0.7**: Sticking to the bleeding edge of the Java ecosystem.
- **Spring Data JPA & Hibernate**: Standardized object-relational mapping.
- **Flyway Database Migrations**: Automated schema versioning (`V1__user_table.sql`, etc.) on start.
- **Jakarta Bean Validation**: Robust incoming request validation (`@NotBlank`, `@Email`, `@PositiveOrZero`).
- **Standardized DTO Split**: Clean separation of write schemas (`UserCreateRequest`, `UserUpdateRequest`) and read
  schemas (`UserResponse`) to protect internals.
- **Thread-safe Mapping Layer**: Component-based mapper class (`UserMapper`) for CPU-efficient, compile-safe, and
  dependency-free entity mapping.
- **Centralized Exception Handling**: A global controller advice (`GlobalExceptionHandler`) translating custom business
  errors (`ResourceNotFoundException`, `EmailAlreadyExistsException`) and validation errors into a standardized JSON
  response.
- **Spring AOP (Aspect Oriented Programming)**: Custom aspects (`LoggingAspect`, `ExecutionTimeAspect`) decoupled from
  the business logic to measure performance and log execution parameters.
- **OpenAPI 3.0 (Swagger)**: Out-of-the-box API documentation using SpringDoc.
- **Testcontainers & JUnit 5**: Containerized integration tests against an ephemeral MySQL instance matching production
  setup exactly.
- **Docker Multi-Stage Builds**: Build-cached, secure, lightweight Eclipse Temurin Alpine runtime containers.

---

## 📁 Folder Structure

A clean, package-by-feature layered structure inside `user-service/src/main/java/com/home_energy_tracker/user_service`:

```text
├── UserServiceApplication.java       # Application entry point
├── api/
│   └── UserApi.java                  # OpenAPI interface defining REST contract
├── aspect/
│   ├── ExecutionTimeAspect.java      # AOP Aspect measuring REST execution times
│   └── LoggingAspect.java            # AOP Aspect logging Service method inputs/outputs
├── config/
│   └── OpenApiConfig.java            # OpenAPI / Swagger UI custom specifications
├── controller/
│   └── UserController.java           # Clean REST controller implementing UserApi
├── dto/
│   ├── UserCreateRequest.java        # Request validation schema for creation
│   ├── UserUpdateRequest.java        # Request validation schema for updates
│   └── UserResponse.java             # Standardized safe response schema
├── entity/
│   └── User.java                     # JPA Entity representing user table in MySQL
├── exception/
│   ├── ResourceNotFoundException.java# Throw when requesting non-existent IDs
│   ├── EmailAlreadyExistsException.j# Throw when attempting to reuse email addresses
│   ├── ErrorResponse.java            # Unified API error payload representation
│   └── GlobalExceptionHandler.java    # Central controller advice mapping exceptions to HttpStatus
├── mapper/
│   └── UserMapper.java               # Bean mapping utility (Entity <-> DTO)
└── repository/
    └── UserRepository.java           # JPA repository interface containing query signatures
```

---

## ⚡ Getting Started

### 📋 Prerequisites

- **Java 21 JDK** installed locally.
- **Docker & Docker Compose** installed and running.

### 🔑 Configuration (.env)

A `.env` file is located at the root of the project to manage environment variables:

```properties
# MySQL DB Configuration
MYSQL_ROOT_PASSWORD=password
MYSQL_DATABASE=home_energy_tracker
# User Service Settings
USER_SERVICE_PORT=8080
SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/home_energy_tracker
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=password
```

### 🐳 Running with Docker Compose

To build the application and start all microservices (including MySQL database with its healthcheck, Flyway migrations,
and the Java containerized app) in detached mode, run:

```bash
docker compose up -d --build
```

The `user-service` is configured with a `depends_on` instruction using `service_healthy` condition. It will wait for the
MySQL container to successfully respond to health checks before booting.

### 💻 Running Locally for Development

1. Spin up the MySQL database using compose:
   ```bash
   docker compose up -d mysql
   ```
2. Navigate to the `user-service` directory:
   ```bash
   cd user-service
   ```
3. Run the service using Maven:
   ```bash
   ./mvnw spring-boot:run
   ```

---

## 📖 API Endpoints & Docs

Once the application is running, access the interactive Swagger Documentation at:
👉 **[http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)**

### Summary of REST Endpoints:

| Method     | Endpoint            | Description                 | Payloads / Request Parameters         |
|:-----------|:--------------------|:----------------------------|:--------------------------------------|
| **POST**   | `/api/v1/user`      | Create a new user           | `UserCreateRequest` (body)            |
| **GET**    | `/api/v1/user/{id}` | Get user details by ID      | None                                  |
| **GET**    | `/api/v1/user`      | Get paginated list of users | `page`, `size`, `sort` (query params) |
| **PUT**    | `/api/v1/user/{id}` | Update details of a user    | `UserUpdateRequest` (body)            |
| **DELETE** | `/api/v1/user/{id}` | Delete a user               | None                                  |

---

## 🧪 Testing

The project includes an isolated test suite containing Mockito unit tests and Testcontainers integration tests.

Run the test suite locally:
```bash
cd user-service
./mvnw clean test
```

---

## 🔥 Production Alerting & Monitoring

We use **Prometheus**, **Grafana**, and **Alertmanager** to implement production-grade metrics scraping and real-time alerting.

### 📢 Telegram Bot Alerting Setup
Real-time alerts are sent to Telegram when services go down or cross warning thresholds.

1. **Get Bot Token**: Talk to `@BotFather` on Telegram, create a new bot, and copy the API token.
2. **Get Chat ID**: Start a chat with your bot, then forward a message to a bot like `@userinfobot` or `@GetMyChatID_Bot` to get your Telegram numerical Chat ID.
3. **Configure `.env`**: Set the credentials in your root `.env` file:
   ```properties
   TELEGRAM_BOT_TOKEN=123456789:ABCdefGhIJKlmNoPQRsTUVwxyZ
   TELEGRAM_CHAT_ID=-987654321
   ```

### 🚨 Alert Rules (`rules.yml`)
The following alerts are configured under `docker/prometheus/rules.yml`:
- **`InstanceDown`**: Triggers if a service container (e.g. `user-service`, `mysql`) goes down for more than 30 seconds.
- **`SpringBootHeapMemoryHigh`**: Triggers if JVM heap memory usage exceeds 85%.
- **`SpringBootCpuUsageHigh`**: Triggers if the application CPU usage exceeds 85%.

### 🖥️ Dashboards & Dash-UIs
- **Grafana**: `http://localhost:3000` (Default Credentials: `admin` / `admin`). It is pre-provisioned with Prometheus as the default datasource.
- **Prometheus Dashboard**: `http://localhost:9090`.
- **Alertmanager Dashboard**: `http://localhost:9093`.

