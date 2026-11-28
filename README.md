# EcoClean — Municipal Smart Waste Telemetry & Route Optimization (PS037)

SOA Programming and Microservices — full-stack implementation covering every item on the grading checklist.

## Services

| Service | Port | Purpose |
|---|---|---|
| MS-EUREKA-SERVER | 8761 | Service discovery |
| API-GATEWAY | 8090 | Ingress, JWT validation, load-balanced routing |
| AUTH-SERVICE | 8081 | JWT authentication (admin/driver/user) |
| BIN-MONITORING-SERVICE | 8082 | Bin registry, IoT fill-level telemetry |
| COLLECTION-SERVICE | 8083 | Pickup scheduling & completion (orchestrator) |
| ROUTE-SERVICE | 8084 | Route CRUD + dynamic route optimization |
| REPORT-SERVICE | 8085 | Citizen reports |

## Checklist → where it is implemented

| Requirement | Implementation |
|---|---|
| **JWT Authentication for admins and drivers** | `AUTH-SERVICE`: `util/JwtUtil` (HS256, 1h expiry), `POST /auth/login` returns `{token, tokenType, expiresInMs, role}`, `GET /auth/validate`, `config/JwtAuthenticationFilter` populates the SecurityContext from the Bearer token. Roles: `ADMIN`, `DRIVER`, `USER`. |
| **API Gateway for routing** | `API-GATEWAY` `application.properties`: explicit routes for all 5 services. `filter/JwtAuthFilter`: global filter — rejects missing/invalid tokens (401), enforces role rules (403), forwards `X-Auth-User` / `X-Auth-Role` to downstream services. |
| **Register services with Eureka** | All 7 services have `eureka.client.service-url.defaultZone=http://localhost:8761/eureka/` and register on startup (verified live on the Eureka dashboard). |
| **Load balancing for high-volume updates** | Gateway routes use `lb://SERVICE-NAME` and Feign clients resolve through Spring Cloud LoadBalancer — run 2 instances of any service and requests round-robin automatically. |
| **Inter-service communication** | `COLLECTION-SERVICE` (Feign): checks fill level in BIN service before scheduling (`schedulePickup`), resets the bin on completion (`completePickup`), updates route status in ROUTE service. `ROUTE-SERVICE` (Feign): pulls full bins from BIN service for `POST /api/routes/optimize`. Internal endpoints live under `/internal/**` and are not exposed by the gateway. |
| **APIs for bin status / pickup scheduling / route planning** | `GET /api/bins`, `PUT /api/bins/{id}/fill-level` (telemetry), `POST /api/collections?binCode=..&collectorName=..&routeId=..`, `PUT /api/collections/{id}/complete`, `POST /api/routes/optimize?routeName=..`, plus CRUD everywhere. |
| **Unit & integration testing** | 43 tests across 6 services: JwtUtilTest (unit), AuthControllerIntegrationTest, BinControllerIntegrationTest, BinFillStatusTest, CollectionServiceTest (mocked Feign), CollectionControllerIntegrationTest (`@MockitoBean` bin client), RouteOptimizationServiceTest, JwtAuthFilterIntegrationTest, ReportControllerIntegrationTest, context-load tests. Run with `./mvnw.cmd test` in each folder. |
| **Deploy services** | `Dockerfile` in every service (multi-stage Maven → JRE), root `docker-compose.yml` with PostgreSQL + all 7 services + env-based config overrides. |

## Role rules enforced by the gateway

| Role | Can do |
|---|---|
| ADMIN | everything |
| DRIVER | read anything, create/complete pickups (`/api/collections/**`) |
| USER | read anything, file reports (`/api/reports/**`) |

## Run locally (dev)

```
cd MS-EUREKA-SERVER        && ./mvnw.cmd spring-boot:run
cd API-GATEWAY             && ./mvnw.cmd spring-boot:run
cd AUTH-SERVICE            && ./mvnw.cmd spring-boot:run
cd BIN-MONITORING-SERVICE  && ./mvnw.cmd spring-boot:run
cd COLLECTION-SERVICE      && ./mvnw.cmd spring-boot:run
cd ROUTE-SERVICE           && ./mvnw.cmd spring-boot:run
cd REPORT-SERVICE          && ./mvnw.cmd spring-boot:run
```

Requires local PostgreSQL with database `Waste-Management` (user `postgres`).

## Run with Docker

```
docker compose up --build
```

## End-to-end demo script (for the review)

```bash
GATEWAY=http://localhost:8090

# 1. Login -> JWT
curl -X POST $GATEWAY/auth/login -H "Content-Type: application/json" \
     -d '{"username":"admin1","password":"adminpass"}'
# -> {"token":"eyJ...","tokenType":"Bearer","role":"ADMIN",...}

TOKEN=eyJ...   # copy from response

# 2. No token -> 401 ; garbage token -> 401
curl -i $GATEWAY/api/bins
curl -i -H "Authorization: Bearer bad.token" $GATEWAY/api/bins

# 3. Valid token -> routed via Eureka to BIN-MONITORING-SERVICE
curl -H "Authorization: Bearer $TOKEN" $GATEWAY/api/bins

# 4. Inter-service: Collection checks Bin fill level before scheduling
curl -X POST "$GATEWAY/api/collections?binCode=90146&collectorName=driver1" -H "Authorization: Bearer $TOKEN"
# bin <70% full -> 400 "pickup not required yet"

# 5. Completing a pickup resets the bin in the Bin service
curl -X PUT $GATEWAY/api/collections/1/complete -H "Authorization: Bearer $TOKEN"

# 6. Route optimization pulls full bins from the Bin service
curl -X POST "$GATEWAY/api/routes/optimize?routeName=Zone1" -H "Authorization: Bearer $TOKEN"
# -> {"route":{...},"orderedStops":["90146 (gate - 90%)"]}
```

## Frontend migration (React app on :5173)

All HTTP calls now go through the gateway with the token attached:

```js
// 1. login stores the token
const res = await fetch("http://localhost:8090/auth/login", {
  method: "POST",
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify({ username, password }),
});
const data = await res.json();
localStorage.setItem("token", data.token);
localStorage.setItem("role", data.role);

// 2. every other call goes to :8090 with the Bearer header
const token = localStorage.getItem("token");
const authHeaders = { "Content-Type": "application/json", Authorization: `Bearer ${token}` };

// was: fetch("http://localhost:8082/api/bins")   -> now:
fetch("http://localhost:8090/api/bins", { headers: authHeaders });

// was: fetch("http://localhost:8081/auth/login")  -> now the login call above
```

Replace every `http://localhost:80xx/...` in the frontend with `http://localhost:8090/...` and add the `Authorization` header — nothing else changes, the paths stay identical.

## Notes

- The JWT secret is shared between AUTH-SERVICE and API-GATEWAY (`jwt.secret` in both `application.properties`). In Docker deployments you can override it per environment.
- `/auth/**` login/register/forgot-password are public; `/auth/validate` requires a token.
- Internal Feign endpoints (`/internal/**`) are intentionally not routed by the gateway — they are cluster-internal only.
- Tests use in-memory H2 (MODE=PostgreSQL) with Eureka disabled, so `./mvnw.cmd test` works without PostgreSQL or network.
