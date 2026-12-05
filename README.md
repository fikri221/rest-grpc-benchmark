# REST vs gRPC Benchmark (Spring Boot + PostgreSQL + k6 + ghz)

A practical, reproducible benchmark comparing **REST (Spring MVC + JSON)** and **gRPC (Netty + Protobuf)** backed by a shared business service layer (`ProductService`) in Spring Boot.

## Architecture & Stack

- **Runtime:** Java 25, Spring Boot `4.2.0`
- **REST:** `spring-boot-starter-webmvc` (Tomcat HTTP/1.1, Jackson JSON) on port `8080` (`GET /api/products/{id}`)
- **gRPC:** `spring-boot-starter-grpc-server` (Netty HTTP/2, Protobuf `4.30.2`, gRPC `1.84.1`) on port `9090` (`project.ProductService/GetProduct`)
- **Database (Stage 8):** PostgreSQL `16-alpine` + Spring Data JPA + HikariCP (`maximum-pool-size=20`), seeded with 1,000 products
- **Monitoring (Stage 7):** Spring Boot Actuator + Micrometer Prometheus (`/actuator/prometheus`), Prometheus (`9091:9090`), Grafana (`3000:3000`)
- **Load Generators:** `k6` (REST & gRPC) and `ghz v0.121.0` (independent gRPC cross-validation)
- **Container Resource Limits:** `app` capped at `2.0` CPUs and `1g` RAM via `docker-compose.yml`

---

## Quick Start

1. **Build the application JAR:**
   ```powershell
   .\mvnw.cmd package -DskipTests
   ```
2. **Start PostgreSQL, App, Prometheus, and Grafana:**
   ```bash
   docker compose up -d --build
   ```
   *(On Windows with Docker inside WSL 2, keep one `wsl -d Ubuntu` session open while running benchmarks so WSL 2 does not auto-shutdown.)*
3. **Verify endpoints:**
   - REST: `http://localhost:8080/api/products/1`
   - Actuator Prometheus: `http://localhost:8080/actuator/prometheus`
   - Prometheus Targets: `http://localhost:9091/targets`
   - Grafana: `http://localhost:3000` (`admin` / `admin`, import JVM Micrometer dashboard `4701`)
4. **Run load tests sequentially (never concurrently):**
   ```powershell
   k6 run -e PROFILE=steady -e DURATION=1m --summary-export=results/rest-db-steady.json k6/rest-benchmark.js
   k6 run -e PROFILE=steady -e DURATION=1m --summary-export=results/grpc-db-steady.json k6/grpc-benchmark.js
   ghz --insecure --proto src/main/proto/product.proto --call project.ProductService.GetProduct -d '{"id":1}' -c 10 --connections 10 -z 60s --format json --output results/ghz-db-steady-10c.json 127.0.0.1:9090
   ```

---

## Benchmark Results

### 1. In-Memory Baseline (`k6`, Stages 4–6)

Payload: single `ProductResponse` (`id`, `name`, `category`, `price`, `stock`, ~80–100 bytes).

| Protocol & Profile | Requests | Throughput (req/s) | Avg (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | Errors |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| REST `smoke` (1 VU, 20 iter) | 20 | 623.11 | 1.019 | 0.000 | 1.433 | 1.601 | 2.923 | 0% |
| gRPC `smoke` (1 VU, 20 iter) | 20 | 793.92 | 1.123 | 0.000 | 1.628 | 2.268 | 2.519 | 0% |
| REST `steady` (10 VUs, 2m) | 2,774,446 | **23,120.37** | 0.326 | 0.000 | 1.007 | 1.008 | 1.516 | 0% |
| gRPC `steady` (10 VUs, 2m) | 1,674,673 | **13,955.52** | 0.506 | 0.506 | 1.035 | 1.506 | 1.768 | 0% |
| REST `ramp` (up to 25 VUs, 3m) | 3,197,166 | **17,762.00** | 0.480 | 0.506 | 1.008 | 1.506 | 2.029 | 0% |
| gRPC `ramp` (up to 25 VUs, 3m) | 2,483,649 | **13,798.03** | 0.565 | 0.520 | 1.250 | 1.516 | 2.520 | 0% |
| REST `stress` (arrival-rate <= 50/s) | 4,274 | 23.74 | 0.343 | 0.504 | 0.692 | 0.757 | 1.667 | 0% |
| gRPC `stress` (arrival-rate <= 50/s) | 4,274 | 23.74 | **0.233** | 0.000 | 0.697 | 0.726 | **0.795** | 0% |

### 2. Database-Backed Realistic Benchmark (`k6`, PostgreSQL, Stage 8)

`steady` profile: 10 VUs, 1 minute, 5s warmup prior to measurement.

| Protocol & Profile | Requests | Throughput (req/s) | Avg (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | Errors |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| REST `steady` (DB-backed) | 184,423 | **3,073.64** | 3.104 | 1.560 | 2.206 | 3.120 | 65.165 | 0% |
| gRPC `steady` (DB-backed) | 160,172 | **2,667.49** | 3.552 | 1.675 | 2.695 | 4.178 | **51.964** | 0% |

### 3. Independent gRPC Cross-Validation (`ghz v0.121.0`, PostgreSQL, Stage 9)

| Scenario | Requests | OK | Throughput (req/s) | Avg (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `ghz` `-c 10 --connections 10` (60s) | 162,635 | 162,625 | **2,710.66** | 3.528 | 1.639 | 2.410 | 3.972 | 53.828 |
| `ghz` `-c 50 --connections 2` (30s, HTTP/2 multiplex) | 121,398 | 121,348 | **4,046.71** | 11.781 | 3.697 | 68.772 | 74.673 | 79.962 |

### 4. Large Payload Benchmark (500 Items, PostgreSQL, Bonus)

Endpoint: `GET /api/products?limit=500` (~40.5 KB JSON) vs `ListProducts(limit=500)` (~19.2 KB Protobuf).

| Tool & Protocol | Requests | Throughput (req/s) | Data Received | Avg (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | Errors |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `k6` REST `steady` (10 VUs, 1m) | 44,932 | **748.64** | 1,743.42 MB (~39.7 KB/req) | 11.558 | 4.692 | 51.059 | 59.647 | 66.576 | 0 |
| `k6` gRPC `steady` (10 VUs, 1m) | 25,921 | **431.69** | **486.17 MB (~19.2 KB/req)** | 20.718 | 4.642 | 48.403 | 50.341 | **52.920** | 0 |
| `ghz` gRPC `-c 10 --connections 10` (30s) | 8,963 | 298.78 | N/A | 33.382 | 47.695 | 52.238 | 53.058 | 54.502 | 10 |

**Large-payload takeaway:** Protobuf cut wire payload size by **~52%** (~19.2 KB vs ~39.7 KB per response) and kept `p99` tail latency lower (`52.92 ms` vs `66.58 ms`), while REST still led in `localhost` throughput (`748.64 req/s` vs `431.69 req/s`) because loopback bandwidth is free and Jackson streams directly without building 500 intermediate Protobuf builder objects. Over bandwidth-constrained or WAN networks, that 52% payload reduction would directly favor gRPC.

---

## Key Conclusions

1. **Small localhost payloads do not automatically favor gRPC:**
   - For tiny ~100-byte unary responses on `localhost`, JSON serialization (Jackson) vs Protobuf takes microseconds. Under high-rate sequential VU loops in `k6`, `k6/http` (HTTP/1.1 keep-alive) achieved higher throughput (`23,120 req/s` vs `13,955 req/s`) because `k6/net/grpc` invokes calls synchronously per VU (no HTTP/2 multiplexing) and parses `.proto` dynamically at runtime.
   - Under controlled, non-saturated load (`stress` at `23.74 req/s`), gRPC showed lower average (`0.233 ms` vs `0.343 ms`) and `p99` latency (`0.795 ms` vs `1.667 ms`).

2. **Database I/O dominates real-world throughput and narrows the protocol gap:**
   - Adding PostgreSQL + JPA reduced throughput from `13k–23k req/s` down to `2.6k–3.0k req/s` and shrank the REST vs gRPC gap from ~66% down to **~15%**. In DB-heavy CRUD services, SQL execution, connection pooling, and transaction overhead outweigh serialization format differences.
   - At `10` VUs DB-backed, gRPC exhibited lower `p99` tail latency (`51.964 ms` vs `65.165 ms`).

3. **`ghz` validates `k6` DB-backed accuracy and demonstrates HTTP/2 multiplexing:**
   - At identical concurrency (`10` workers, `10` connections), `ghz` (`2,710.66 req/s`) matched `k6` (`2,667.49 req/s`) within **~1.6%**, confirming the measurement is not skewed by client tooling.
   - Increasing concurrency to `50` over just **2 TCP connections** via HTTP/2 multiplexing boosted gRPC throughput by **+49%** (`4,046.71 req/s`), while `p90` rose to `68.77 ms` due to HikariCP pool contention (`maximum-pool-size=20` < `50` concurrent requests).

4. **When to choose which:**
   - **Choose REST (HTTP/1.1 or HTTP/2 + JSON)** for public/browser APIs, simple CRUD services where DB latency dominates, and ecosystems valuing human-readable payloads and universal tooling.
   - **Choose gRPC (HTTP/2 + Protobuf)** for internal microservice-to-microservice communication, large/nested payloads, high-concurrency multiplexing over few connections, strict schema contracts, and streaming RPCs.
