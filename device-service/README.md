# Device Service (`device-service`)

A core microservice responsible for registering, managing, and tracking smart energy IoT devices.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **PostgreSQL Database**: Storage backend for IoT device entities.
* **Flyway Migrations**: Auto-versions schema on startup (`V1__device_table.sql`).
* **gRPC Client**: Establishes lightweight communication channels with `user-service:9090` to verify owner user ID
  validity before completing device registration.

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Available publicly via Kong Gateway `/device-service/v3/api-docs` with Basic Auth).
* **Base Path**: `/api/v1/device`

## 📁 Key Packages

* `api/`: REST OpenAPI routing interfaces.
* `controller/`: REST controllers implementing the API endpoints.
* `dto/`: Jakarta-validated request/response data transfer records (`DeviceCreateRequest`, `DeviceResponse`).
* `entity/`: Spring Data JPA Device model mappings.
* `repository/`: Spring Data JPA PostgreSQL query definitions.
