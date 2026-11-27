# LinkShortener

A microservices URL shortener built with **Spring Boot**, **Spring Cloud Gateway**, **PostgreSQL**, **Redis**, **Apache Kafka**, and **ClickHouse**, featuring a minimalist light/dark web interface, an analytics dashboard, and Kubernetes manifests.

## Features

- **Minimalist Web UI (`/`):** Centered paste-to-shorten input that animates into the generated short link with one-click copy and a light/dark theme toggle.
- **URL Validation:** Client- and server-side checks (`http://`/`https://` scheme, valid syntax, host presence) with clear error feedback.
- **High-Speed Redirects:** `redirect-service` checks Redis first for sub-millisecond lookups, falling back to `links-service` (`/internal/links/{code}`) on cache miss and repopulating Redis.
- **Async Click Analytics:** Every `302` redirect publishes a `ClickEvent` (code, timestamp, referrer, user-agent, SHA-256 IP hash) to Kafka without blocking redirects.
- **Analytics Dashboard (`/dashboard.html`):** Aggregates total clicks, unique visitors, 7-day time-series charts, top referrers, devices, and browsers powered by ClickHouse (`MergeTree`).

## Architecture

```mermaid
flowchart LR
    Client["Browser / Client"] -->|"Port 80 / 8080"| GW["api-gateway (Gateway WebMVC + UI)"]

    GW -->|"POST /shorten"| Links["links-service (:8081)"]
    GW -->|"GET /{code}"| Redirect["redirect-service (:8082)"]
    GW -->|"GET /api/analytics/**"| Analytics["analytics-service (:8083)"]

    Links --> Postgres[("PostgreSQL 17")]
    Links -->|"Write-through"| Redis[("Redis Cache")]

    Redirect -->|"Fast lookup"| Redis
    Redirect -.->|"Cache miss"| Links
    Redirect -->|"Async ClickEvent"| Kafka(("Apache Kafka"))

    Kafka --> Analytics
    Analytics --> ClickHouse[("ClickHouse (MergeTree)")]
```

### Services

| Service | Port | Responsibility |
| :--- | :--- | :--- |
| `api-gateway` | `8080` | Routing and static UI (`index.html`, `dashboard.html`) |
| `links-service` | `8081` | URL validation, Base62 `SecureRandom` code generation, PostgreSQL persistence, Flyway migrations |
| `redirect-service` | `8082` | Cache-aside `302` redirects and async Kafka `ClickEvent` publishing |
| `analytics-service` | `8083` | Kafka consumer, User-Agent/referrer enrichment, ClickHouse storage and query API |

## Tech Stack

- **Backend:** Java 17, Spring Boot 4.2, Spring Cloud 2026.0 (Gateway Server WebMVC), Spring Boot Actuator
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

### Run Unit & Controller Tests
```bash
cd redirect-service && ./gradlew test
cd ../analytics-service && ./gradlew test
```

## API

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/shorten` | Form param `longUrl` → returns `201 Created` with the 8-char code (or `400 Bad Request` with reason) |
| `GET` | `/{code}` | Redirects (`302 Found`) to the original URL, or `404 Not Found` |
| `GET` | `/api/analytics/{code}/summary` | Returns `{ code, totalClicks, uniqueVisitors, last24hClicks }` |
| `GET` | `/api/analytics/{code}/timeseries?days=7` | Returns daily click counts for the last `days` days |
| `GET` | `/api/analytics/{code}/breakdown` | Returns top referrers, device types, and browsers |
