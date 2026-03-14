# Microservices Rate Limiting — micro-lab

Rate limiting implementation on a Spring Cloud Gateway + k3d (Kubernetes) microservices stack.

## Architecture

```
Client
  │
  ▼
Traefik Ingress  ──── Layer 1: 100 req/s per IP (Traefik Middleware)
  │
  ▼
api-gateway (Spring Cloud Gateway)
  ├── RateLimitFilter  ── Layer 2: 5 req/s per user (Resilience4j)
  └── JwtAuthFilter    ── RS256 JWT validation → sets X-User header
  │
  ├──▶ auth-service     (register / login / refresh)
  ├──▶ progress-service (learning progress tracker)
  └──▶ task-service     (task management)
```

## Rate Limiting

| Layer | Technology | Limit | Key |
|---|---|---|---|
| Ingress | Traefik Middleware | 100 req/s | Per client IP |
| Gateway | Resilience4j RateLimiter | 5 req/s | Per `X-User` header |

- `X-User` is extracted from the JWT subject by `JwtAuthFilter` and set on every forwarded request
- Each user gets an **independent** token bucket — alice's requests don't consume bob's quota
- `limitRefreshPeriod=1s`, `timeoutDuration=0` (immediate rejection, no queuing)
- Returns `429 Too Many Requests` with `X-RateLimit-Limit: 5` and `Retry-After: 1` headers

## JWT (RS256)

Auth-service issues **RS256** tokens. The api-gateway validates them using the RSA public key loaded from `classpath:certs/public.pem` at startup.

## Kubernetes Setup

Cluster: **k3d** (k3s in Docker) running in WSL Ubuntu-22.04

```
kubectl get pods
# auth-service, progress-service, task-service, api-gateway, postgres, traefik, zipkin
```

## Key Files

| File | Description |
|---|---|
| `springboot-microservices/api-gateway/` | Spring Cloud Gateway source |
| `springboot-microservices/k8s/` | Kubernetes manifests |
| `rate-limit-tests.postman_collection.json` | Postman test collection (6 folders, 16 requests) |
| `create_postman_collection.py` | Script that generates the Postman collection |
| `JwtAuthFilter.java` | RS256 JWT validation filter (api-gateway) |

## Postman Tests

Import `rate-limit-tests.postman_collection.json` into Postman.

**Prerequisites:**
```bash
# In WSL
kubectl port-forward deployment/api-gateway 9090:8080
```

| Folder | What it tests |
|---|---|
| 1. Setup | Register + Login (saves JWT to `{{token}}`) |
| 2. Basic Rate Limit Checks | Single pass, 429 + headers, auth exempt |
| 3. Burst Test | 10 iterations via Collection Runner → first 5 pass, 6-10 get 429 |
| 4. Per-User Isolation | alice and bob have independent buckets |
| 5. Recovery | Window resets after 1s |
| 6. Traefik Layer | Ingress-level rate limiting (port 8090) |

## Tech Stack

- **Java 17** + Spring Boot 3 + Spring Cloud Gateway
- **Resilience4j** (`resilience4j-spring-boot3`, `resilience4j-reactor`)
- **JJWT** (RS256 JWT validation)
- **Traefik** (Ingress controller with rate limit middleware)
- **k3d** / k3s / Kubernetes
- **PostgreSQL** (auth, progress, task databases)
- **Zipkin** (distributed tracing)
