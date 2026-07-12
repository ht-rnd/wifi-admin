# WiFi Admin

WiFi Admin is a Spring Boot REST application for managing WiFi configurations. It stores WiFi configuration data in PostgreSQL and synchronizes updates with an external SOAP-based WiFi Platform.

## Technology Stack

- Java 25
- Spring Boot 4
- Spring Data JPA
- Flyway
- PostgreSQL
- Spring Web Services (SOAP Client)
- Docker Compose
- Gradle
- Testcontainers

---

# Prerequisites

Before running the application, ensure the following are installed:

- Java 25
- Docker & Docker Compose

---

# Running the Application

## 1. Clone the repository

```bash
git clone <repository-url>
cd wifi-admin
```

## 2. Start the application

This project utilizes Spring Boot Docker Compose support. You do not need to run docker-compose up manually; Spring Boot will automatically detect your compose.yaml and start the required PostgreSQL and SOAP Platform mock containers when the application starts.

```bash
./gradlew bootRun
```

The application will be available at:

```
http://localhost:8081
```

(Note: The Docker containers will automatically shut down when you stop the application.)

---

# SOAP Client Generation

SOAP client classes are generated automatically from the WSDL during compilation.

The generated sources are located under:

```
build/generated/sources/wsdl2java
```

To regenerate SOAP classes manually:

```bash
./gradlew wsdl2java
```

or simply rebuild the project:

```bash
./gradlew clean build
```

No generated sources should be committed to Git.

---

# Database

Flyway migrations are executed automatically during application startup.

To recreate the database:

```bash
docker compose down -v
docker compose up -d
```

---

# Running Tests

Run all tests:

```bash
./gradlew test
```

Run a full clean build:

```bash
./gradlew clean build
```

---

# Example REST Request

```
PUT /api/v1/wifi-configurations
Content-Type: application/json
```

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G",
  "encryptionType": "WPA2_PSK",
  "password": "seed-wifi-01"
}
```

---

# SOAP Configuration

SOAP endpoint configuration is located in `application.yml`.

Example:

```yaml
wifi-admin:
  soap:
    endpoint: http://localhost:8080/platform
    actions:
      get-cpe-id: http://wifi-admin.local/platform/v1#getCpeID
      update-cpe-id: http://wifi-admin.local/platform/v1#updateCpeId
```

---

# Troubleshooting

## SOAP classes are missing

Run:

```bash
./gradlew clean build
```

The `wsdl2java` task executes automatically before compilation.

## Database connection issues

Ensure PostgreSQL is running:

```bash
docker ps
```

If necessary, recreate the database:

```bash
docker compose down -v
docker compose up -d
```

## SOAP Platform unavailable

Verify that the SOAP mock is running:

```
http://localhost:8080/platform
```