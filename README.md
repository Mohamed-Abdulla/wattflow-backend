# Home Energy Tracker - Microservices Architecture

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
        Kong -->|Route /api/v1/user| US[user-service:8080]
        Kong -->|Route /api/v1/device| DS[device-service:8080]
        Kong -->|Route /api/v1/ingestion| IS[ingestion-service:8080]
        Kong -->|Route /api/v1/usage| UGS[usage-service:8080]
        
        DS -->|gRPC: Port 9090| US
        IS -->|Kafka Publisher| Kafka[Kafka Broker: energy-usage]
        Kafka -->|Kafka Consumer| UGS
        UGS -->|Write Timeseries| Influx[(InfluxDB)]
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
   Ingestion and historical data query routes are secured using Kong's `key-auth` plugin (Requiring header
   `apikey: super-secret-api-key`).
4. **OpenAPI Schema Protection**:
   All `/v3/api-docs` routes are secured using Kong's `basic-auth` plugin. Browsers or spec-fetch aggregators must
   authenticate using:
   - **Username**: `developer`
   - **Password**: `password123`

---

## 📖 API Endpoints & Aggregated Specs

### 🗂️ Central Developer Portal

Instead of viewing documentation across fragmented URLs, we run a unified spec portal:
👉 **[http://localhost:8084](http://localhost:8084)**

Select the microservice from the dropdown menu (top right) to inspect and execute queries. Since the OpenAPI
specifications are protected, your browser will dynamically show a native login prompt when loading the specs. Enter
your credentials (e.g. Username: `developer`, Password: `password123`) to unlock them.

### Summary of REST Endpoints:

| Service               | Method     | Endpoint (Kong Base: `http://localhost:8000`) | Description                      | Auth Header Required           |
|:----------------------|:-----------|:----------------------------------------------|:---------------------------------|:-------------------------------|
| **user-service**      | **POST**   | `/api/v1/user`                                | Create a new user                | None                           |
| **user-service**      | **GET**    | `/api/v1/user/{id}`                           | Get user details by ID           | None                           |
| **user-service**      | **GET**    | `/api/v1/user`                                | Get paginated list of users      | None                           |
| **user-service**      | **PUT**    | `/api/v1/user/{id}`                           | Update details of a user         | None                           |
| **user-service**      | **DELETE** | `/api/v1/user/{id}`                           | Delete a user                    | None                           |
| **device-service**    | **POST**   | `/api/v1/device`                              | Register a new device            | None                           |
| **device-service**    | **GET**    | `/api/v1/device/{id}`                         | Get device details by ID         | None                           |
| **device-service**    | **GET**    | `/api/v1/device`                              | Get all registered devices       | None                           |
| **device-service**    | **GET**    | `/api/v1/device/user/{id}`                    | Get devices by User ID           | None                           |
| **device-service**    | **PUT**    | `/api/v1/device/{id}`                         | Update device details            | None                           |
| **device-service**    | **DELETE** | `/api/v1/device/{id}`                         | Delete a device                  | None                           |
| **ingestion-service** | **POST**   | `/api/v1/ingestion`                           | Ingest single device telemetry   | `apikey: super-secret-api-key` |
| **ingestion-service** | **POST**   | `/api/v1/ingestion/batch`                     | Ingest batch of device telemetry | `apikey: super-secret-api-key` |
| **usage-service**     | **GET**    | `/api/v1/usage/device/{deviceId}`             | Fetch timeseries usage history   | `apikey: super-secret-api-key` |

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
  *[User Service Docs](file:///Users/mohamedabdulla/Documents/Developer/Builds/Microservices/home-energy-tracker/user-service/README.md)
  **
* 📱 *
  *[Device Service Docs](file:///Users/mohamedabdulla/Documents/Developer/Builds/Microservices/home-energy-tracker/device-service/README.md)
  **
* 📡 *
  *[Ingestion Service Docs](file:///Users/mohamedabdulla/Documents/Developer/Builds/Microservices/home-energy-tracker/ingestion-service/README.md)
  **
* 📈 *
  *[Usage Service Docs](file:///Users/mohamedabdulla/Documents/Developer/Builds/Microservices/home-energy-tracker/usage-service/README.md)
  **

---

## 🧪 Testing

We provide a repeatable integration script to verify end-to-end user registration, device mapping, gRPC lookup
validation, telemetry batch ingestion, and database timeseries retrieval:
```bash
./test_api.sh
```

---

## 🔥 Production Alerting & Monitoring

* **Grafana**: `http://localhost:3000` (Datasource pre-configured to scrape Prometheus metrics).
* **Prometheus Dashboard**: `http://localhost:9090`.
* **Alertmanager Dashboard**: `http://localhost:9093` (Alerting triggers Telegram notifications for `InstanceDown`,
  `SpringBootHeapMemoryHigh`, and `SpringBootCpuUsageHigh`).
