## Running the application

### Prerequisites

Before running the application, make sure the following tools are installed:

* Java 21
* Docker and Docker Compose
* Maven, or use the included Maven Wrapper

The application is a Spring Boot REST service that acts as a wrapper around a mocked SOAP platform.

---

## 1. Start the SOAP platform mock

From the project root directory, start the Mockoon SOAP platform mock:

```bash
docker compose up -d
```

The SOAP mock platform will be available at:

```text
http://localhost:8080/platform
```

To check whether the container is running:

```bash
docker compose ps
```

To stop the mock platform:

```bash
docker compose down
```

---

## 2. Run the Spring Boot application

Go to the Spring Boot application directory:

```bash
cd wif-admin
```

Run the application with Maven Wrapper:

```bash
./mvnw spring-boot:run
```

On Windows, use:

```bash
mvnw.cmd spring-boot:run
```

Alternatively, if Maven is installed globally:

```bash
mvn spring-boot:run
```

The REST application will start on:

```text
http://localhost:8081
```

The port is configured in:

```text
src/main/resources/application.properties
```

---

## 3. Configuration

The SOAP platform URL and SOAPAction values are configured in:

```text
src/main/resources/application.properties
```

Example:

```properties
server.port=8081

soap.default-uri=http://localhost:8080/platform
soap.action.get-cpe=http://wifi-admin.local/platform/v1#getCpeID
soap.action.update-cpe=http://wifi-admin.local/platform/v1#updateCpeId
```

The default active profile is `dev`, configured with:

```properties
spring.profiles.default=dev
```

Development-specific logging is configured in:

```text
src/main/resources/application-dev.properties
```

Production-specific logging is configured in:

```text
src/main/resources/application-prd.properties
```

---

## 4. REST API usage

### Get WiFi configuration

Request:

```http
GET http://localhost:8081/wifi-parameter/CPE_001
```

Example response:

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

### Update WiFi configuration

Request:

```http
PUT http://localhost:8081/wifi-parameter
Content-Type: application/json
```

Example body:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G-Updated",
  "encryptionType": "WPA2_PSK",
  "password": "seed-wifi-01"
}
```

Example response:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G-Updated",
  "encryptionType": "WPA2_PSK",
  "password": "seed-wifi-01"
}
```

---

## 5. Validation rules

The REST API validates incoming requests before calling the SOAP platform.

Required fields:

* `cpeId`
* `wifiBand`
* `ssid`

Optional fields:

* `encryptionType`
* `password`

If `encryptionType` is not provided, it defaults to:

```text
OPEN
```

For secured encryption types, a password is required.

Example invalid request:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G",
  "encryptionType": "WPA2_PSK"
}
```

Example error response:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "password is required for secured encryption types"
}
```

---

## 6. Error responses

The API returns standardized error responses in the following format:

```json
{
  "code": "ERROR_CODE",
  "message": "Error message"
}
```

Common HTTP statuses:

| Status            | Meaning                                                                       |
| ----------------- | ----------------------------------------------------------------------------- |
| `400 Bad Request` | Invalid request body, validation error, or malformed JSON                     |
| `404 Not Found`   | CPE was not found on the SOAP platform                                        |
| `502 Bad Gateway` | SOAP platform error, timeout, invalid SOAP response, or communication failure |

Example `404` response:

```json
{
  "code": "CPE_NOT_FOUND",
  "message": "CPE CPE_999 not found"
}
```

Example `502` response:

```json
{
  "code": "SOAP_PLATFORM_ERROR",
  "message": "SOAP platform communication error"
}
```

---

## 7. Running tests

From the `wif-admin` directory, run:

```bash
./mvnw clean test
```

On Windows:

```bash
mvnw.cmd clean test
```

Or, if Maven is installed globally:

```bash
mvn clean test
```

The test suite includes:

* REST controller tests
* request validation tests
* malformed JSON handling test
* SOAP error mapping test
* REST-to-SOAP mapper tests

---

## 8. Useful development commands

Start SOAP mock:

```bash
docker compose up -d
```

Stop SOAP mock:

```bash
docker compose down
```

Run Spring Boot application:

```bash
cd wif-admin
./mvnw spring-boot:run
```

Run tests:

```bash
cd wif-admin
./mvnw clean test
```

Build the application:

```bash
cd wif-admin
./mvnw clean package
```

Run packaged application:

```bash
java -jar target/*.jar
```

If the build produces a WAR file instead of a JAR, run:

```bash
java -jar target/*.war
```
