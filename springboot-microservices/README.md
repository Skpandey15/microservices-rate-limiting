# Spring Boot Microservices

A production-ready microservices architecture built with Spring Boot 3.2.x, Spring Cloud, and PostgreSQL.

## Architecture

```
Client (Angular/React) → API Gateway (8080) → Auth Service (8081)
                                            → Progress Service (8082)
                      ↕
             Eureka Server (8761)
             PostgreSQL (5432)
```

### Services

| Service          | Port | Description                             |
|------------------|------|-----------------------------------------|
| eureka-server    | 8761 | Netflix Eureka service registry         |
| api-gateway      | 8080 | Spring Cloud Gateway with JWT filtering |
| auth-service     | 8081 | JWT authentication and user management  |
| progress-service | 8082 | Technology learning progress tracking   |

---

## Prerequisites

- Java 21
- Maven 3.8+
- Docker & Docker Compose
- OpenSSL (for key generation)

---

## Setup

### Step 1: Generate RSA Keys

RSA keys are required for JWT signing. Generate them once and share `public.pem` across all services.

```bash
cd auth-service/src/main/resources/certs
chmod +x generate-keys.sh
./generate-keys.sh
```

This creates:
- `private.pem` — used by auth-service to sign JWTs (keep secret)
- `public.pem` — used by api-gateway and progress-service to verify JWTs

Copy `public.pem` to the other services:

```bash
cp auth-service/src/main/resources/certs/public.pem \
   api-gateway/src/main/resources/certs/public.pem

cp auth-service/src/main/resources/certs/public.pem \
   progress-service/src/main/resources/certs/public.pem
```

For Docker deployments, also create a shared `certs/` directory at the project root:

```bash
mkdir -p certs
cp auth-service/src/main/resources/certs/private.pem certs/
cp auth-service/src/main/resources/certs/public.pem certs/
```

### Step 2: Build All Services

```bash
mvn clean package -DskipTests
```

### Step 3: Run with Docker Compose

```bash
docker-compose up -d
```

Check services are running:

```bash
docker-compose ps
docker-compose logs -f api-gateway
```

### Step 4: Run Locally (without Docker)

Start PostgreSQL and create databases:

```sql
CREATE DATABASE auth_db;
CREATE DATABASE progress_db;
CREATE USER myapp WITH PASSWORD 'myapp_secret_2024';
GRANT ALL PRIVILEGES ON DATABASE auth_db TO myapp;
GRANT ALL PRIVILEGES ON DATABASE progress_db TO myapp;
```

Start each service in order:

```bash
# Terminal 1
cd eureka-server && mvn spring-boot:run

# Terminal 2
cd auth-service && mvn spring-boot:run

# Terminal 3
cd progress-service && mvn spring-boot:run

# Terminal 4
cd api-gateway && mvn spring-boot:run
```

---

## API Endpoints

All requests go through the API Gateway at `http://localhost:8080`.

### Authentication (`/api/auth`)

#### Register

```
POST /api/auth/register
Content-Type: application/json

{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "SecurePass123"
}
```

#### Login

```
POST /api/auth/login
Content-Type: application/json

{
  "email": "john@example.com",
  "password": "SecurePass123"
}
```

Response:
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "uuid-string",
    "tokenType": "Bearer",
    "expiresIn": 900000,
    "user": {
      "id": "uuid",
      "name": "John Doe",
      "email": "john@example.com",
      "role": "ROLE_USER"
    }
  }
}
```

#### Refresh Token

```
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "uuid-string"
}
```

#### Logout

```
POST /api/auth/logout
Content-Type: application/json

{
  "refreshToken": "uuid-string"
}
```

#### Get Current User

```
GET /api/auth/me
Authorization: Bearer <accessToken>
```

### Progress Service (`/api/progress`)

All progress endpoints require `Authorization: Bearer <accessToken>`.

#### Get All Technologies

```
GET /api/progress/technologies
GET /api/progress/technologies?category=BACKEND
GET /api/progress/technologies?status=IN_PROGRESS
GET /api/progress/technologies?name=Spring
```

Categories: `FRONTEND`, `BACKEND`, `DEVOPS`, `DATABASE`, `MOBILE`, `OTHER`
Statuses: `NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`

#### Create Technology

```
POST /api/progress/technologies
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "name": "Spring Boot",
  "category": "BACKEND",
  "description": "Java framework for building microservices",
  "totalTopics": 10,
  "startDate": "2024-01-01",
  "targetDate": "2024-03-31"
}
```

#### Get Technology

```
GET /api/progress/technologies/{id}
Authorization: Bearer <accessToken>
```

#### Update Technology

```
PUT /api/progress/technologies/{id}
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "name": "Spring Boot 3",
  "category": "BACKEND",
  "description": "Updated description",
  "totalTopics": 15
}
```

#### Delete Technology

```
DELETE /api/progress/technologies/{id}
Authorization: Bearer <accessToken>
```

#### Add Topic

```
POST /api/progress/technologies/{techId}/topics
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "title": "Dependency Injection",
  "description": "Learn Spring DI container",
  "resources": "https://docs.spring.io/spring-framework/docs/current/reference/html/core.html",
  "notes": "Focus on @Bean, @Component, @Autowired",
  "orderIndex": 1
}
```

#### Update Topic

```
PUT /api/progress/technologies/{techId}/topics/{topicId}
Authorization: Bearer <accessToken>
Content-Type: application/json
```

#### Mark Topic Complete

```
PATCH /api/progress/technologies/{techId}/topics/{topicId}/complete
Authorization: Bearer <accessToken>
```

#### Progress Summary

```
GET /api/progress/summary
Authorization: Bearer <accessToken>
```

---

## Service Discovery

Access the Eureka dashboard at: `http://localhost:8761`

---

## Monitoring

Actuator endpoints are exposed at `/actuator/health` for each service.

- Eureka: `http://localhost:8761/actuator/health`
- Auth Service: `http://localhost:8081/actuator/health`
- Progress Service: `http://localhost:8082/actuator/health`
- API Gateway: `http://localhost:8080/actuator/health`

---

## Environment Variables

See `.env` file for configurable values:

| Variable                 | Default             | Description                      |
|--------------------------|---------------------|----------------------------------|
| `POSTGRES_USER`          | `myapp`             | PostgreSQL username               |
| `POSTGRES_PASSWORD`      | `myapp_secret_2024` | PostgreSQL password               |
| `AUTH_DB`                | `auth_db`           | Auth service database name        |
| `PROGRESS_DB`            | `progress_db`       | Progress service database name    |
| `JWT_ACCESS_EXPIRATION`  | `900000`            | Access token expiry (ms, 15 min)  |
| `JWT_REFRESH_EXPIRATION` | `604800000`         | Refresh token expiry (ms, 7 days) |

---

## Security Notes

- RSA 2048-bit keys used for JWT signing (RS256 algorithm)
- Access tokens expire in 15 minutes
- Refresh tokens expire in 7 days and are stored in the database
- All sensitive routes protected by the API Gateway JWT filter
- Passwords hashed with BCrypt strength 12
- CORS configured for `localhost:4200` and `localhost:3000`
- Services run as non-root users in Docker containers

---

## Project Structure

```
springboot-microservices/
├── pom.xml                          # Parent POM
├── docker-compose.yml
├── .env
├── certs/                           # Shared RSA keys (created after key generation)
├── scripts/
│   └── create-multiple-dbs.sh       # PostgreSQL init script
├── eureka-server/
├── api-gateway/
├── auth-service/
│   └── src/main/resources/certs/
│       └── generate-keys.sh         # RSA key generation script
└── progress-service/
```
