# Wattflow - Microservices Architecture

Authentication is implemented with Keycloak, a Redis-backed web BFF, Kong, and Spring Security resource servers. Start
with the [development setup guide](DEVELOPMENT_SETUP.md), then read
the [Keycloak configuration reference](KEYCLOAK_CONFIGURATION.md) and the
detailed [authentication security guide](AUTHENTICATION_SECURITY.md).

A production-ready, highly optimized, and clean microservices architecture designed to monitor and manage home energy
tracking telemetry.

---

## 🏗️ System Architecture

```mermaid
graph TD
    Client[Client / test_api.sh] -->|Public REST: Port 8000| Kong[Kong API Gateway]
    Developer[Developer / Browser] -->|Swagger Portal: Port 8084| SwaggerPortal[Central Swagger UI]
    
    subgraph Private Docker Network (energy-network)
        SwaggerPortal -->|Aggregates JSON specs| Kong
        Kong -->|/api/v1/auth and /api/v1/web| BFF[web-bff:8085]
        Kong -->|Route /api/v1/user| US[user-service:8080]
        Kong -->|Route /api/v1/device| DS[device-service:8080]
        Kong -->|Route /api/v1/ingestion| IS[ingestion-service:8080]
        Kong -->|Route /api/v1/usage| UGS[usage-service:8080]
        
        DS -->|gRPC: Port 9090| US
        IS -->|Kafka Publisher| Kafka[Kafka Broker: energy-usage]
        Kafka -->|Kafka Consumer| UGS
        UGS -->|Write Timeseries| Influx[(InfluxDB)]
        BFF -->|OIDC| KC[Keycloak]
        BFF -->|Server-side sessions| Redis[(Redis)]
    end
```

---

## 🛠️ Unified Tech Stack & Best Practices

All backend services in this repository strictly adhere to modern software engineering best practices:

* **Java 21 & Spring Boot 4.0.7**: Bleeding-edge runtime ecosystem.
* **Flyway Schema Migrations**: DB schemas are versioned alongside codebase versions.
* **Spring AOP (Aspect Oriented Programming)**: Performance and logging aspects (`LoggingAspect`, `ExecutionTimeAspect`)
  are decoupled from business classes.
* **Global Exception Model**: Shared error schema (`ErrorResponse`) with central advice controller translation.
* **Multi-Stage Docker builds**: Builds are cached, optimized, and execute inside Eclipse Temurin JRE containers.

---

## 🛡️ Production Security Architecture

The browser uses `web-bff` and receives only an opaque `wattflow_session` cookie. The BFF stores OAuth tokens in Redis
and forwards only validated access tokens to the resource services. Mobile, CLI, Postman, and machine clients use Bearer
JWTs directly. All Spring services independently validate Keycloak issuer, signature, expiry, audience, roles, and
scopes. Kong strips untrusted `X-User-*` headers.

Keycloak's public OIDC routes are separate from its private administration routes. Keycloak uses a dedicated PostgreSQL
database; the BFF uses Redis for shared sessions. Direct Access Grant/password flow is development-only.

To mimic strict production-grade security, the following controls are configured:

1. **Private Network Port Hardening**:
   All Spring Boot services (`user-service`, `device-service`, `ingestion-service`, `usage-service`) are completely
   isolated. Their ports are **not** exposed to the host machine. Only Kong exposes public routing interfaces.
2. **Gateway-Level Controls**:
   - **Global Rate Limiting**: Limit traffic to max 100 requests per minute to block brute-force/abuse.
   - **CORS Handling**: Cross-Origin Resource Sharing is validated globally by the gateway.
   - **SSL/TLS Termination**: Edge gateway terminates certificates. Internal routing is plaintext, reducing database and
     server computational overhead.
3. **API Authentication**:
   APIs use OAuth2 Bearer access tokens issued by Keycloak. Kong provides edge controls, while every Spring resource
   service independently validates the token, audience, scopes, roles, and resource ownership.
4. **OpenAPI Schema Access**:
   All microservice `/v3/api-docs` routes are routed via Kong Gateway and currently accessible publicly for developer
   testing. Keycloak authentication integration for Swagger will be added in a future update.

---

## 📖 API Endpoints & Aggregated Specs

### 🗂️ Central Developer Portal

Instead of viewing documentation across fragmented URLs, we run a unified spec portal:
👉 **[http://localhost:8084](http://localhost:8084)**

Select the microservice from the dropdown menu (top right) to inspect and execute queries.

### Summary of REST Endpoints:

| Service               | Method     | Endpoint (Kong Base: `http://localhost:8000`) | Description                      | Auth Header Required |
|:----------------------|:-----------|:----------------------------------------------|:---------------------------------|:---------------------|
| **user-service**      | **POST**   | `/api/v1/user`                                | Create a new user                | Bearer JWT           |
| **user-service**      | **GET**    | `/api/v1/user/{id}`                           | Get user details by ID           | Bearer JWT           |
| **user-service**      | **GET**    | `/api/v1/user`                                | Get paginated list of users      | Admin Bearer JWT     |
| **user-service**      | **PUT**    | `/api/v1/user/{id}`                           | Update details of a user         | Bearer JWT           |
| **user-service**      | **DELETE** | `/api/v1/user/{id}`                           | Delete a user                    | Admin Bearer JWT     |
| **device-service**    | **POST**   | `/api/v1/device`                              | Register a new device            | Bearer JWT           |
| **device-service**    | **GET**    | `/api/v1/device/{id}`                         | Get device details by ID         | Bearer JWT           |
| **device-service**    | **GET**    | `/api/v1/device`                              | Get all registered devices       | Admin Bearer JWT     |
| **device-service**    | **GET**    | `/api/v1/device/user/{id}`                    | Get devices by User ID           | Bearer JWT           |
| **device-service**    | **PUT**    | `/api/v1/device/{id}`                         | Update device details            | Bearer JWT           |
| **device-service**    | **DELETE** | `/api/v1/device/{id}`                         | Delete a device                  | Bearer JWT           |
| **ingestion-service** | **POST**   | `/api/v1/ingestion`                           | Ingest single device telemetry   | Scoped Bearer JWT    |
| **ingestion-service** | **POST**   | `/api/v1/ingestion/batch`                     | Ingest batch of device telemetry | Scoped Bearer JWT    |
| **usage-service**     | **GET**    | `/api/v1/usage/device/{deviceId}`             | Fetch timeseries usage history   | Scoped Bearer JWT    |

---

## ⚡ Getting Started

### 📋 Prerequisites

- **Java 21 JDK** installed locally.
- **Docker & Docker Compose** running.

### 🐳 Running the Stack

To build and start the entire microservices stack (including databases, message brokers, gateway routing, and
documentation portal):

```bash
docker compose up -d --build
```

### 💻 Local Service Documentation

To read specific service setups, refer to:

* 👤 *
  *[User Service Docs](user-service/README.md)
  **
* 📱 *
  *[Device Service Docs](device-service/README.md)
  **
* 📡 *
  *[Ingestion Service Docs](ingestion-service/README.md)
  **
* 📈 *
  *[Usage Service Docs](usage-service/README.md)
  **

---

## 🧪 Testing

The repeatable integration script provisions local authentication users and verifies OIDC discovery, Bearer JWT
validation, roles, scopes, Kong routing, identity ownership, ingestion, and usage:
```bash
export WATTFLOW_TEST_PASSWORD='local-only-password'
./test_api.sh
```

---

## 🔥 Production Alerting & Monitoring

* **Grafana**: `http://localhost:3000` (Datasource pre-configured to scrape Prometheus metrics).
* **Prometheus Dashboard**: `http://localhost:9090`.
* **Alertmanager Dashboard**: `http://localhost:9093` (Alerting triggers Telegram notifications for `InstanceDown`,
  `SpringBootHeapMemoryHigh`, and `SpringBootCpuUsageHigh`).
