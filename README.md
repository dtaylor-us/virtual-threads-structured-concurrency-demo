# MISO Grid Operations Dashboard

A demonstration Spring Boot application showcasing **Virtual Threads** and **Structured Concurrency** in the context of electrical grid operations. Built for an architecture summit presentation comparing three concurrency strategies: sequential execution, virtual threads, and structured concurrency.

## Tech Stack

| Component        | Version    | Notes                                                        |
| ---------------- |------------| ------------------------------------------------------------ |
| JDK              | 25         | Required for Structured Concurrency (preview feature)        |
| Spring Boot      | 3.4.5      | Latest stable as of May 2025                                 |
| Maven            | 3.9+       | Build tool                                                   |
| Dependencies     | Spring Web | Single dependency — intentionally minimal for demo purposes  |

## Simulated Backend Services

The application includes four simulated MISO backend services, each returning hardcoded realistic data with an artificial delay to mimic real-world latency:

| Service                | Simulated Latency | Description                              |
| ---------------------- | ----------------- | ---------------------------------------- |
| LMP Pricing            | 1,200 ms          | Locational Marginal Prices by zone       |
| Load Forecast          | 1,500 ms          | Demand forecasts by region               |
| Generation Outages     | 800 ms            | Current plant outages and maintenance    |
| Congestion Alerts      | 1,000 ms          | Transmission congestion between zones    |

## API Endpoints

### Dashboard Aggregation

These three endpoints call all four backend services and return the same aggregated response. The difference is how they coordinate the calls.

| Endpoint                         | Strategy                          | Expected Response Time |
| -------------------------------- | --------------------------------- | ---------------------- |
| GET /dashboard/sequential        | Sequential (one-by-one)           | \~4,500 ms (sum)       |
| GET /dashboard/virtual-threads   | Parallel via Virtual Threads      | \~1,500 ms (max)       |
| GET /dashboard/structured        | Parallel via Structured Concurrency | \~1,500 ms (max)     |

Example response:

```json
{
  "prices": [...],
  "forecasts": [...],
  "outages": [...],
  "congestionAlerts": [...],
  "responseTimeMs": 1504,
  "strategy": "STRUCTURED_CONCURRENCY"
}
```

### Failure Demonstrations

These endpoints simulate a backend service failure to demonstrate how each strategy handles errors.

| Endpoint                                  | Behavior                                                                  | Expected Response Time |
| ----------------------------------------- | ------------------------------------------------------------------------- | ---------------------- |
| GET /dashboard/failure-demo/structured    | Forecast service fails at 300ms; all sibling tasks cancelled immediately  | \~300 ms               |
| GET /dashboard/failure-demo/sequential    | Pricing service completes (1.2s) before failure is discovered             | \~1,500 ms             |

## Prerequisites

- **JDK 25** — Required for Structured Concurrency (preview feature). Install via [SDKMAN](https://sdkman.io/), [Adoptium](https://adoptium.net/), or [Oracle](https://jdk.java.net/25/).

```bash
# Using SDKMAN
sdk install java 25-open
sdk use java 25-open
```

- **Maven 3.9+** — Or use the included Maven Wrapper (./mvnw).
- **jq** (optional) — For pretty-printing JSON responses in the terminal.

## Getting Started

### 1. Clone the repository

```bash
git clone <repository-url>
cd grid-dashboard
```

### 2. Verify your JDK version

```bash
java -version
# Expected: openjdk version "25"
```

### 3. Build the project

```bash
./mvnw clean compile
```

The --enable-preview flag is configured in pom.xml for both the compiler and the Spring Boot Maven plugin. No manual flags needed.

### 4. Run the application

```bash
./mvnw spring-boot:run
```

You should see:

```
Started GridDashboardApplication in X.XX seconds
Tomcat started on port 8080
```

### 5. Test the endpoints

```bash
# Sequential — expect ~4500ms
curl -s http://localhost:8080/dashboard/sequential | jq '.responseTimeMs, .strategy'

# Virtual Threads — expect ~1500ms
curl -s http://localhost:8080/dashboard/virtual-threads | jq '.responseTimeMs, .strategy'

# Structured Concurrency — expect ~1500ms
curl -s http://localhost:8080/dashboard/structured | jq '.responseTimeMs, .strategy'

# Failure demo — Structured (~300ms fast fail)
curl -s http://localhost:8080/dashboard/failure-demo/structured

# Failure demo — Sequential (~1500ms wasted work)
curl -s http://localhost:8080/dashboard/failure-demo/sequential
```

## Demo Script

A convenience script is included to run all endpoints in sequence:

```bash
chmod +x demo.sh
./demo.sh
```

demo.sh:

```bash
#!/bin/bash

echo ""
echo "=============================="
echo " MISO Grid Dashboard Demo"
echo " JDK 25 + Spring Boot 3.4.5"
echo "=============================="
echo ""

echo "--- 1. SEQUENTIAL ---"
RESULT=$(curl -s http://localhost:8080/dashboard/sequential)
echo "$RESULT" | jq '{strategy: .strategy, responseTimeMs: .responseTimeMs}'
echo ""

echo "--- 2. VIRTUAL THREADS ---"
RESULT=$(curl -s http://localhost:8080/dashboard/virtual-threads)
echo "$RESULT" | jq '{strategy: .strategy, responseTimeMs: .responseTimeMs}'
echo ""

echo "--- 3. STRUCTURED CONCURRENCY ---"
RESULT=$(curl -s http://localhost:8080/dashboard/structured)
echo "$RESULT" | jq '{strategy: .strategy, responseTimeMs: .responseTimeMs}'
echo ""

echo "--- 4. FAILURE: STRUCTURED (fast fail) ---"
curl -s http://localhost:8080/dashboard/failure-demo/structured
echo ""

echo "--- 5. FAILURE: SEQUENTIAL (wasted work) ---"
curl -s http://localhost:8080/dashboard/failure-demo/sequential
echo ""
```

## Project Structure

```
grid-dashboard/
├── pom.xml
├── demo.sh
└── src/
    └── main/
        ├── java/
        │   └── org/
        │       └── miso/
        │           └── griddashboard/
        │               ├── GridDashboardApplication.java
        │               ├── controller/
        │               │   ├── DashboardController.java
        │               │   └── FailureDemoController.java
        │               ├── model/
        │               │   ├── LmpPrice.java
        │               │   ├── LoadForecast.java
        │               │   ├── GenerationOutage.java
        │               │   ├── CongestionAlert.java
        │               │   └── DashboardResponse.java
        │               └── service/
        │                   ├── LmpPricingService.java
        │                   ├── LoadForecastService.java
        │                   ├── OutageService.java
        │                   └── CongestionService.java
        └── resources/
            └── application.properties
```

## Key Concepts Demonstrated

### Virtual Threads (Finalized — JDK 21+)

Lightweight threads managed by the JVM rather than the OS. Millions can exist simultaneously because they consume very little memory when blocked on I/O. Enabled in Spring Boot with a single property:

```properties
spring.threads.virtual.enabled=true
```

### Structured Concurrency (Preview — JDK 25)

A concurrency model where parallel tasks are treated as a single unit of work within a defined scope. Key benefits:

- **Automatic cancellation** — If one subtask fails, all sibling subtasks are cancelled immediately
- **No orphaned threads** — The try-with-resources scope guarantees all threads are cleaned up
- **Clean error propagation** — Exceptions from subtasks surface predictably
- **Readable stack traces** — Unlike CompletableFuture chains or reactive streams

### Why Not Reactive (WebFlux)?

Reactive programming solved the throughput problem but introduced significant complexity: callback chains, unfamiliar operators, unreadable stack traces, and a steep learning curve. Virtual threads achieve the same throughput benefits while keeping the imperative programming model that teams already know.

## Architecture Implications

1. **Thread pool tuning becomes unnecessary** for I/O-bound workloads — virtual threads eliminate the need to calculate optimal pool sizes.
2. **Reactive frameworks become optional** — teams can achieve the same throughput with simpler imperative code.
3. **Failure handling improves** — structured concurrency prevents wasted work and resource leaks by design.
4. **Migration is incremental** — virtual threads require one config line; structured concurrency can be adopted in specific aggregation services without rewriting everything.
