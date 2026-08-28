# Ingestion Service (`ingestion-service`)

A high-performance gateway service built to handle high-frequency REST telemetry inputs and dispatch them to Kafka
topics.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **Apache Kafka Broker integration**: Serializes telemetry into `EnergyUsageEvent` JSON records and publishes to the
  `energy-usage` topic.
* **HTTP Connection Pooling**: Implements `PoolingHttpClientConnectionManager` on `RestTemplate` to optimize out TCP/TLS
  handshake latency in high-frequency client calls.
* **Parallel Data Simulator**: Embedded fixed thread pool executor executing concurrent regional grid concentrator
  pushes. Bundles and sends data points in a single POST request per thread to `/batch` endpoints.

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Available publicly via Kong Gateway `/ingestion-service/v3/api-docs` with Basic
  Auth).
* **Base Path**: `/api/v1/ingestion`

## 📁 Key Packages

* `api/`: REST routing interfaces.
* `controller/`: Batch and single telemetry endpoint controllers.
* `service/`: Kafka publisher services.
* `simulation/`: Fixed thread pool simulator classes.
