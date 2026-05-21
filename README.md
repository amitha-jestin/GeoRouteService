# Geo Route Service

Spring Boot REST service that calculates the shortest land route between two countries using BFS.

## Tech Stack
- Java 17+
- Spring Boot
- Maven
- RestTemplate
- JUnit 5
- MockMvc

## Endpoint
`GET /routing/{origin}/{destination}`

Example:

`GET /routing/cze/ita`

Response (`200 OK`):

```json
{
  "route": ["CZE", "AUT", "ITA"]
}
```

Error (`400 Bad Request`):

```json
{
  "errorCode": "NO_ROUTE_FOUND",
  "message": "No land route found between ISL and JPN"
}
```

Unknown country (`400 Bad Request`):

```json
{
  "errorCode": "UNKNOWN_COUNTRY",
  "message": "Unknown country code: XYZ"
}
```

Startup data load failure (`503 Service Unavailable`):

```json
{
  "errorCode": "DATA_LOAD_FAILED",
  "message": "Failed to fetch country data"
}
```

## How It Works
- Country data is fetched once at startup from:
  `https://raw.githubusercontent.com/mledoze/countries/master/countries.json`
- The service fails fast during startup if the dataset cannot be fetched or parsed
- The service stores borders in memory as an immutable `Map<String, List<String>>`
- BFS guarantees shortest route by border crossings
- The route search uses a predecessor map to reconstruct the shortest path efficiently

## Build and Run

### 1. Build
```bash
mvn clean package
```

### 2. Run
```bash
mvn spring-boot:run
```

Service starts on default port `8080`.
The application loads country data during startup before accepting requests.

## Configuration
The default configuration lives in `src/main/resources/application.properties`.

- `georoute.data-url`: source of the country dataset
- `georoute.connect-timeout`: HTTP connect timeout for dataset fetch
- `georoute.read-timeout`: HTTP read timeout for dataset fetch

## Run Tests
```bash
mvn test
```
