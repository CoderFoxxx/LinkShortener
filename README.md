# LinkShortener

A microservices URL shortener built with **Spring Boot**, **Spring Cloud Gateway**, **PostgreSQL**, **Redis**, **Apache Kafka**, and **ClickHouse**, featuring a minimalist light/dark web interface, JWT authentication, one-time & temporary links, owner-scoped analytics, and Kubernetes manifests.

## Features

- **Minimalist Web UI (`/`):** Centered paste-to-shorten input that animates into the generated short link with one-click copy, light/dark theme toggle, and inline icon controls for link expiration (`10m`, `1h`, `24h`, `7d`) and one-time links.
- **Authentication UI (`/auth.html`):** Sign in / sign up flow backed by `identity-service` issuing JWT access and refresh tokens.
- **One-Time & Temporary Links (Authenticated Users):**
  - **One-time links:** Atomically consumed in PostgreSQL on first redirect (`410 Gone` afterward) and never cached in Redis.
  - **Temporary links:** Expire at `expires_at` (`410 Gone` afterward), with Redis cache TTL capped to `min(REDIS_TTL_MINUTES, remaining link TTL)`.
- **Owner-Scoped Management & Privacy:** `api-gateway` validates JWTs and injects a verified `X-User-Id` header so users only view, edit, delete, and inspect analytics for their own links (while anonymous permanent shortening remains open on `/`).
- **URL Validation:** Client- and server-side checks (`http://`/`https://` scheme, valid syntax, host presence) with clear error feedback.
- **High-Speed Redirects:** `redirect-service` checks Redis first for sub-millisecond lookups, falling back to `links-service` (`/internal/links/{code}`) on cache miss and repopulating Redis.
- **Async Click Analytics:** Every `302` redirect publishes a `ClickEvent` (code, timestamp, referrer, user-agent, language, country, UTM params, cache hit, latency, SHA-256 IP hash) to Kafka without blocking redirects.
- **Analytics Dashboard (`/dashboard.html`):** Top Links leaderboard, paginated All Links table with status badges (`Active`, `One-time`, `Used`, `Temporary`, `Expired`) and inline Edit/Delete actions, `24h`/`7d`/`30d`/`90d` time-series charts, peak hours, bot filtering, and 8 breakdown dimensions powered by ClickHouse (`MergeTree`).

## Architecture

```mermaid
flowchart LR
    Client["Browser / Client"] -->|"Port 80 / 8080"| GW["api-gateway (Gateway WebMVC + JWT Filter + UI)"]

    GW -->|"POST /shorten, /api/links/**"| Links["links-service (:8081)"]
    GW -->|"GET /{code}"| Redirect["redirect-service (:8082)"]
    GW -->|"GET /api/analytics/**"| Analytics["analytics-service (:8083)"]
    GW -->|"POST /api/auth/**"| Identity["identity-service (:8084)"]

    Links --> Postgres[("PostgreSQL 17 (links)")]
    Links -->|"Write-through / Evict"| Redis[("Redis Cache")]

    Identity --> IdentityDB[("PostgreSQL 17 (identity)")]

    Redirect -->|"Fast lookup"| Redis
    Redirect -.->|"Cache miss / One-time"| Links
    Redirect -->|"Async ClickEvent"| Kafka(("Apache Kafka"))

    Kafka --> Analytics
    Analytics --> ClickHouse[("ClickHouse (MergeTree)")]
    Analytics -.->|"Ownership check"| Links
```

### Services

| Service | Port | Responsibility |
| :--- | :--- | :--- |
| `api-gateway` | `8080` | Routing, JWT validation (`X-User-Id` injection), and static UI (`index.html`, `dashboard.html`, `auth.html`) |
| `links-service` | `8081` | URL validation, Base62 `SecureRandom` code generation, atomic one-time consumption, owner-scoped CRUD & pagination, PostgreSQL + Flyway |
| `redirect-service` | `8082` | Cache-aside `302` redirects, `410 Gone` handling, and async Kafka `ClickEvent` publishing |
| `analytics-service` | `8083` | Kafka consumer, User-Agent/UTM/header enrichment, owner-verified ClickHouse analytics API |
| `identity-service` | `8084` | User registration, login, BCrypt password hashing, JWT access/refresh token issuance & rotation |

## Configuration (Docker Environment Variables)

| Variable | Default | Description |
| :--- | :--- | :--- |
| `SHORT_CODE_LENGTH` | `8` | Generated Base62 short code length (`links-service` & `api-gateway` route) |
| `REDIS_TTL_MINUTES` | `10` | Redis cache TTL in minutes (`links-service` & `redirect-service`) |
| `MAX_COLLISION_RETRIES` | `5` | Max DB unique-constraint retry attempts on code generation (`links-service`) |

## Tech Stack

- **Backend:** Java 17, Spring Boot 4.2, Spring Cloud 2026.0 (Gateway Server WebMVC), Spring Security, Spring Boot Actuator, JJWT
- **Data & Messaging:** PostgreSQL 17 (Flyway), Redis, Apache Kafka (KRaft), ClickHouse (`clickhouse-jdbc`)
- **Frontend:** Vanilla HTML/CSS/JS + Chart.js (`api-gateway/src/main/resources/static/`)
- **Orchestration:** Kubernetes (`k8s/`) & Docker Compose (`compose.yaml`)

## Running on Kubernetes

1. Build the service images:
   ```bash
   docker compose build
   ```
   *(For Minikube, load the images into the cluster with `minikube image load`.)*

2. Deploy with Kustomize:
   ```bash
   kubectl apply -k k8s/
   kubectl get pods -n linkshortener
   ```

## Running with Docker Compose

```bash
docker compose up -d --build
```

- **Shortener UI:** `http://localhost:8080`
- **Analytics Dashboard:** `http://localhost:8080/dashboard.html`
- **Sign In / Sign Up:** `http://localhost:8080/auth.html`

### Run Unit & Controller Tests
```bash
cd redirect-service && ./gradlew test
cd ../analytics-service && ./gradlew test
```

## API

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/shorten` | Optional (Required for one-time / TTL) | JSON `{ longUrl, isOneTime, ttlInMinutes }` → returns `201 Created` with the short code |
| `GET` | `/api/links?page=0&size=10` | Bearer JWT | Returns paginated list of the signed-in user's links |
| `PATCH` | `/api/links/{code}` | Bearer JWT | Updates destination URL (`{ longUrl }`) for owned link |
| `DELETE` | `/api/links/{code}` | Bearer JWT | Deletes an owned link and evicts Redis cache |
| `GET` | `/{code}` | Public | Redirects (`302 Found`), `410 Gone` if expired/used, or `404 Not Found` |
| `POST` | `/api/auth/register` | Public | Registers a user and returns `{ accessToken, refreshToken }` |
| `POST` | `/api/auth/login` | Public | Authenticates a user and returns `{ accessToken, refreshToken }` |
| `POST` | `/api/auth/refresh` | Public | Rotates a refresh token and returns `{ token, refreshToken }` |
| `GET` | `/api/analytics/top` | Bearer JWT | Returns top clicked links owned by the user |
| `GET` | `/api/analytics/{code}/summary` | Bearer JWT | Returns total/unique/24h clicks, trend %, human vs bot, cache hit rate, latency |
| `GET` | `/api/analytics/{code}/timeseries?range=7d` | Bearer JWT | Returns hourly (`24h`) or daily (`7d`/`30d`/`90d`) click counts |
| `GET` | `/api/analytics/{code}/hourly` | Bearer JWT | Returns 0–23h peak hours distribution |
| `GET` | `/api/analytics/{code}/breakdown` | Bearer JWT | Returns referrers, devices, browsers, OS, languages, countries, and UTM tags |
