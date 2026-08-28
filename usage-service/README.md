# Usage Service (`usage-service`)

A high-performance timeseries analytics service responsible for consuming telemetry from Kafka and persisting it into
InfluxDB.

---

## 🛠️ Tech Stack & Properties

* **Java 21 & Spring Boot 4.0.7**
* **Apache Kafka Consumer**: Subscribed to the `energy-usage` topic.
* **InfluxDB Timeseries DB**: Direct connection for writing points (`energy_usage`) and executing Flux queries.
* **Flux Querying**: Exposes historical API query lookups with input regex sanitization against Flux injection.

## 📖 API Documentation

* **OpenAPI Path**: `/v3/api-docs` (Available publicly via Kong Gateway `/usage-service/v3/api-docs` with Basic Auth).
* **Base Path**: `/api/v1/usage`

## 📁 Key Packages

* `api/`: REST routing interfaces.
* `controller/`: REST controller handling historical queries.
* `consumer/`: Kafka listener and InfluxDB writer.
