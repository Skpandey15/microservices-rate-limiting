# Microservices Observability Setup Notes
**Date:** 2026-03-14

---

## What Was Implemented

### 1. Distributed Tracing & Log Monitoring
- **Micrometer Tracing** (replaces Sleuth — Sleuth is NOT compatible with Spring Boot 3.x)
- **Loki4j appender** — pushes logs directly from each service to Loki via HTTP (no Promtail needed)
- **Zipkin** — distributed trace visualization
- **Grafana** — log visualization UI (PLG stack)

### 2. Services Updated
All 5 services updated with tracing + Loki logging:
- `eureka-server`
- `auth-service`
- `task-service`
- `progress-service`
- `api-gateway`

### 3. Dependencies Added (each service's pom.xml)
```xml
<!-- Micrometer Tracing -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-brave</artifactId>
</dependency>
<!-- Zipkin reporter -->
<dependency>
    <groupId>io.zipkin.reporter2</groupId>
    <artifactId>zipkin-reporter-brave</artifactId>
</dependency>
<!-- Loki log appender -->
<dependency>
    <groupId>com.github.loki4j</groupId>
    <artifactId>loki-logback-appender</artifactId>
    <version>1.5.2</version>
</dependency>
```
> eureka-server: no Zipkin dependency (it's a registry, not a traced service)

### 4. application.yml additions (each service)
```yaml
management:
  tracing:
    sampling:
      probability: 1.0
  zipkin:
    tracing:
      endpoint: ${ZIPKIN_URL:http://localhost:9411/api/v2/spans}

loki:
  url: ${LOKI_URL:http://localhost:3100/loki/api/v1/push}

logging:
  pattern:
    level: "%5p [${spring.application.name},%X{traceId:-},%X{spanId:-}]"
```

### 5. logback-spring.xml (each service)
Key points:
- Must use `logback-spring.xml` (not `logback.xml`) — enables `<springProperty>` tag
- Must include Spring Boot defaults to register converters:
  ```xml
  <include resource="org/springframework/boot/logging/logback/defaults.xml"/>
  ```
- Use `${PID:-}` NOT `%pid` — `%pid` is invalid in Spring Boot 3.x strict logback mode
- Log pattern includes traceId and spanId from MDC:
  ```
  %d{yyyy-MM-dd HH:mm:ss.SSS} %5p [appName,%X{traceId:-},%X{spanId:-}] ${PID:-} --- [%15.15t] %-40.40logger{39} : %m%n%wEx
  ```

### 6. Kubernetes Observability Stack (k8s/observability.yaml)
Deployed to k3d cluster (`k3d-micro-lab`):
- **Loki** — log aggregation (port 3100)
- **Zipkin** — trace UI (port 9411)
- **Grafana** — dashboard UI (port 3000), served at `/grafana` sub-path

### 7. Ingress (k8s/ingress.yaml)
- `/grafana` → grafana:3000
- `/zipkin` → zipkin:9411

---

## Access URLs
| Tool    | URL                              |
|---------|----------------------------------|
| Grafana | http://localhost:8090/grafana    |
| Zipkin  | http://localhost:8090/zipkin     |
| App API | http://localhost:8090/api/...    |

---

## Viewing Logs in Grafana

### All services at once (recommended):
1. Go to **http://localhost:8090/grafana**
2. Click **Explore** (compass icon)
3. Select **Loki** datasource
4. Switch to **Code** mode
5. Run this query:
```logql
{app=~"auth-service|task-service|progress-service|api-gateway"}
```

### Filter by log level (e.g. errors only):
```logql
{app=~"auth-service|task-service|progress-service|api-gateway"} |= "ERROR"
```

### Search by traceId across all services:
```logql
{app=~"auth-service|task-service|progress-service|api-gateway"} |= "YOUR-TRACE-ID"
```

---

## k3d Cluster Info
- Cluster name: `k3d-micro-lab`
- Nodes: `k3d-micro-lab-server-0`, `k3d-micro-lab-agent-0`, `k3d-micro-lab-agent-1`
- Ingress via Traefik on port `8090`
- kubectl access: `docker exec k3d-micro-lab-server-0 kubectl ...`

## Docker Image Tags (must match k8s deployments)
| Service          | Tag  |
|------------------|------|
| auth-service     | 1.0  |
| task-service     | 1.0  |
| api-gateway      | 1.0  |
| progress-service | 2.0  |
| eureka-server    | 1.0  |

## Rebuild Steps (when code changes)
```bash
# 1. Build JAR
JAVA_HOME="/c/Program Files/Java/jdk-21.0.10" \
  /c/Users/Sunil/.m2/wrapper/dists/apache-maven-3.9.6-bin/439sdfsg2nbdob9ciift5h5nse/apache-maven-3.9.6/bin/mvn.cmd \
  package -DskipTests -q

# 2. Build Docker image (from service directory)
docker build -t auth-service:1.0 .   # adjust tag per service

# 3. Save to tar and import to ALL 3 nodes
docker save auth-service:1.0 -o /tmp/auth.tar
for node in k3d-micro-lab-server-0 k3d-micro-lab-agent-0 k3d-micro-lab-agent-1; do
  docker exec -i $node ctr images import - < /tmp/auth.tar
done

# 4. Restart deployment
docker exec k3d-micro-lab-server-0 kubectl rollout restart deployment/auth-service
```

---

## Common Errors & Fixes

### `[pid] is not a valid conversion word`
- **Cause:** `%pid` is not registered in Spring Boot 3.x logback strict mode
- **Fix:** Replace `%pid` with `${PID:-}` in `logback-spring.xml`
- Also add: `<include resource="org/springframework/boot/logging/logback/defaults.xml"/>`

### `[wEx] is not a valid conversion word`
- **Cause:** `%wEx` (WhitespaceThrowableProxy) not registered
- **Fix:** Same as above — include `defaults.xml`

### Pods use old image after rebuild
- **Cause:** Images only imported to `server-0` but pod scheduled on `agent-0`/`agent-1`
- **Fix:** Always import to ALL 3 nodes: `server-0`, `agent-0`, `agent-1`

### Wrong image tag (pod uses `:1.0`, you built `:latest`)
- **Cause:** k8s deployment spec uses versioned tags
- **Fix:** `docker tag service:latest service:1.0` before importing

### Loki shows no data / query keeps running
- **Cause:** Service using old image without `logback-spring.xml`
- **Fix:** Rebuild, retag, reimport to all nodes, rollout restart

---

## Circuit Breaker (Resilience4j) — Already Implemented in task-service

### States
| State     | Behaviour                                          |
|-----------|----------------------------------------------------|
| CLOSED    | Normal — all requests pass through                 |
| OPEN      | All requests instantly rejected (fallback called)  |
| HALF-OPEN | Limited requests allowed to test recovery          |

### Key Config (application.yml)
```yaml
resilience4j:
  circuitbreaker:
    instances:
      taskService:
        slidingWindowSize: 10
        failureRateThreshold: 50
        waitDurationInOpenState: 10s
        permittedNumberOfCallsInHalfOpenState: 3
```

### Where do rejected requests go?
- Rejected requests are NOT saved automatically
- They immediately call the `@CircuitBreaker fallback method`
- If you need to save them: store in Redis/DB in the fallback, or use a retry queue

### Kafka + Data Inconsistency — Better than Circuit Breaker
- **Recommended approach:** Dead Letter Topic (DLT) + pause/resume consumer
- Send bad events to DLT, pause listener, alert team, resume after fix
- Circuit breaker is NOT ideal for Kafka — it doesn't save/replay events
