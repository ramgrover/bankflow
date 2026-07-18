<div align="center">

# 🏦 BankFlow

### Digital Banking Microservices Platform

**Java 17 · Spring Boot 3 · Spring Cloud · Angular 17 · MySQL · Redis · Docker**

[![CI](https://github.com/ramgrover/bankflow/actions/workflows/ci.yml/badge.svg)](https://github.com/ramgrover/bankflow/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-17-DD0031?logo=angular&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

A cloud-ready digital banking platform built as **five independent Spring Boot microservices**
behind a JWT-secured API gateway — featuring service discovery, circuit breakers,
saga-style fault-tolerant transfers, Redis caching + pub/sub messaging, and an Angular 17 client.

</div>

> 💡 **New to the codebase or prepping to talk about it?** See **[INTERVIEW_PREP.md](INTERVIEW_PREP.md)** —
> a plain-English, flashcard-style walkthrough of every concept in this project.

---

## 🖥 A look inside

|  |  |
| :---: | :---: |
| ![Dashboard](docs/screenshots/dashboard.png) | ![Transfers](docs/screenshots/transfers.png) |
| **Dashboard** — live balances & recent activity | **Transfers** — saga-backed money movement |
| ![Login](docs/screenshots/login.png) | ![Notifications](docs/screenshots/notifications.png) |
| **Login** — JWT-secured sessions | **Notifications** — driven by Redis pub/sub events |

## ✨ What it does

Register in seconds, get a pre-funded checking + savings account, and move money between
accounts. Behind that simple UI, every transfer exercises a genuinely distributed workflow:

- 🔐 **JWT authentication** issued by the account service, validated centrally at the gateway
- 💸 **Fault-tolerant transfers** — a two-step saga (debit → credit) with **automatic
  compensation**: if crediting the destination fails after the debit committed, the money
  is returned to the source and the transfer is recorded as `REVERSED`
- ⚡ **Redis caching** on account lookups with a *fail-open* error handler — a cache outage
  degrades to MySQL instead of taking the service down
- 📨 **Redis pub/sub messaging** — completed transfers publish events that the notification
  service consumes asynchronously; notifications never block money movement
- 🛡️ **Resilience4j circuit breakers + exponential-backoff retries** around every
  cross-service call, with business rejections excluded from failure metrics
- 🚦 **Redis-backed rate limiting** per user at the gateway
- 🔎 **Eureka service discovery** with client-side load balancing (`lb://` routing + OpenFeign)

## 🏗 Architecture

```mermaid
flowchart LR
    subgraph Client
        A[Angular 17 SPA<br/>reactive forms · JWT interceptor]
    end

    subgraph Edge
        G[API Gateway :8080<br/>JWT validation · rate limiting · CORS]
    end

    subgraph Services
        ACC[Account Service :8081<br/>auth · accounts · balances]
        TRF[Transfer Service :8082<br/>saga orchestration · circuit breaker]
        NTF[Notification Service :8083<br/>event consumer]
    end

    subgraph Infrastructure
        EUR[Eureka Discovery :8761]
        MY[(MySQL<br/>db per service)]
        RD[(Redis<br/>cache · rate limit · pub/sub)]
    end

    A -->|HTTPS /api/*| G
    G -->|lb://account-service| ACC
    G -->|lb://transfer-service| TRF
    G -->|lb://notification-service| NTF
    TRF -->|OpenFeign + Resilience4j<br/>debit / credit| ACC
    TRF -.->|publish transfer event| RD
    RD -.->|subscribe| NTF
    ACC <-->|cache accounts| RD
    G <-->|token buckets| RD
    ACC & TRF & NTF --> MY
    ACC & TRF & NTF & G <-.->|register / discover| EUR
```

**Trust boundary:** the gateway is the only public entry point. It validates the JWT once,
strips any client-supplied identity headers, and forwards the authenticated `X-User-Id`
downstream. Balance mutations live on `/internal/**` endpoints that are never routed by
the gateway — they are reachable only service-to-service.

## 💥 Failure walkthrough — the resume-worthy part

What happens when the account service dies mid-transfer?

1. `transfer-service` debits the source account ✅ — then the account service crashes
2. The credit call fails → **Resilience4j retries** with exponential backoff (3 attempts)
3. Still failing → the **compensating transaction** credits the money back to the source
4. The transfer is persisted as `REVERSED` with a human-readable reason — no money is lost
5. Sustained failures **trip the circuit breaker**, so subsequent requests fail fast
   instead of piling up threads; the circuit half-opens after 10s to probe recovery

Concurrent transfers against the same account are serialized with **pessimistic row locks**
(`SELECT … FOR UPDATE`), so double-spends can't slip through a read-modify-write race.

## 🚀 Quick start

**One command** (requires Docker):

```bash
docker compose up --build
```

| URL | What |
| --- | --- |
| http://localhost:4200 | 🖥 Angular app |
| http://localhost:8080 | 🚪 API gateway |
| http://localhost:8761 | 🔎 Eureka dashboard |
| http://localhost:8081/swagger-ui.html | 📜 Account API docs |
| http://localhost:8082/swagger-ui.html | 📜 Transfer API docs |
| http://localhost:8083/swagger-ui.html | 📜 Notification API docs |

Register two users (each gets $5,000 checking / $15,000 savings demo funds), copy an
account number from the second user's dashboard, and send a transfer from the first —
the recipient gets a notification via Redis pub/sub.

<details>
<summary><b>Run locally without Docker (for development)</b></summary>

Prereqs: JDK 17, Node 20+, MySQL 8 (root/`bankflow`), Redis 7.

```bash
# infra only via Docker (optional)
docker compose up -d mysql redis

# backend — start each service (databases are auto-created)
cd backend
./mvnw -pl discovery-server spring-boot:run
./mvnw -pl api-gateway spring-boot:run
./mvnw -pl account-service spring-boot:run
./mvnw -pl transfer-service spring-boot:run
./mvnw -pl notification-service spring-boot:run

# frontend — dev server proxies /api to the gateway
cd frontend
npm install
npm start          # http://localhost:4200
```

</details>

## 📡 API overview

All routes go through the gateway (`:8080`); every service also publishes a full
OpenAPI/Swagger contract.

| Method | Endpoint | Description | Auth |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Create user + default accounts, returns JWT | — |
| `POST` | `/api/auth/login` | Authenticate, returns JWT | — |
| `GET` | `/api/auth/me` | Current user profile | 🔒 |
| `GET` | `/api/accounts` | List my accounts | 🔒 |
| `GET` | `/api/accounts/{number}` | Account lookup (Redis-cached) | 🔒 |
| `POST` | `/api/transfers` | Execute a transfer (saga) | 🔒 |
| `GET` | `/api/transfers` | My transfer history | 🔒 |
| `GET` | `/api/notifications` | My notifications | 🔒 |
| `POST` | `/api/notifications/mark-seen` | Mark notifications seen | 🔒 |

## 🧪 Testing & CI

```bash
cd backend && ./mvnw verify      # unit tests across all services
cd frontend && npm run build     # strict-mode production build
```

Unit tests cover the interesting paths — saga compensation on failed credits,
insufficient-funds rejection, ownership checks with refunds, cache-safe balance math —
and **GitHub Actions gates every push and PR to `main`** with backend tests, a strict
Angular production build, and a full Docker Compose image build.

## 🗂 Project structure

```
bankflow/
├── backend/
│   ├── discovery-server/       # Eureka service registry
│   ├── api-gateway/            # Spring Cloud Gateway · JWT filter · rate limiter
│   ├── account-service/        # Auth (BCrypt + JWT) · accounts · Redis cache
│   ├── transfer-service/       # Saga orchestration · Resilience4j · event publisher
│   └── notification-service/   # Redis pub/sub consumer · notifications API
├── frontend/                   # Angular 17 · standalone components · reactive forms
├── docker-compose.yml          # Full stack: MySQL, Redis, 5 services, nginx SPA
└── .github/workflows/ci.yml    # Build + test gates on every merge
```

## 🛠 Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | Angular 17 (standalone components, signals, reactive forms, lazy routes) |
| Edge | Spring Cloud Gateway, Redis rate limiter, JWT (jjwt) |
| Services | Spring Boot 3.2, Spring Data JPA, OpenFeign, Resilience4j |
| Discovery | Netflix Eureka |
| Data | MySQL 8 (database per service), Redis 7 (cache + pub/sub) |
| Security | BCrypt password hashing, HS256 JWTs, gateway-stripped identity headers |
| Docs | springdoc-openapi / Swagger UI per service |
| Delivery | Docker multi-stage builds, Docker Compose, GitHub Actions |

---

<div align="center">

Built by **Ram Grover** · [GitHub](https://github.com/ramgrover)

</div>
