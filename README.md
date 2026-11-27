# LinkShortener

A minimalist, fast URL shortener built with **Spring Boot**, **PostgreSQL**, **Redis**, and **Flyway**, featuring a clean single-input web interface with light/dark theme support.

## Features

- **Minimalist Web UI:** Centered paste-to-shorten input that animates into the generated short link with one-click copy and a light/dark theme toggle.
- **URL Validation:** Client- and server-side checks (`http://`/`https://` scheme, valid syntax, host presence) with clear error feedback.
- **Cache-Aside Redirects:** Checks Redis first for sub-millisecond lookups, falling back to PostgreSQL on cache miss (and repopulating Redis) or if Redis is unavailable.
- **Collision-Safe Short Codes:** Generates 8-character Base62 codes with `SecureRandom` and automatic retry on unique-constraint collisions.
- **Schema Migrations:** Versioned database schema managed by Flyway.

## Architecture

```mermaid
flowchart LR
    Client["Browser / Client"] -->|"POST /shorten"| Controller["LinkShorteningController"]
    Client -->|"GET /{code}"| Controller
    Controller --> Service["LinkShorteningService"]
    Service -->|"1. Check / Set (TTL 10m)"| Redis[("Redis Cache")]
    Service -->|"2. Persist / Fallback"| Repo["LinkRepository (JPA)"]
    Repo --> Postgres[("PostgreSQL")]
```

### Design Choices
- **`302 Found` redirects** instead of `301` so links can be expired/updated later and redirects aren't permanently cached by browsers.
- **Base62 `SecureRandom` codes** with DB uniqueness retry rather than sequential IDs, avoiding predictable/enumerable links.
- **Alphanumeric route constraint (`/{code:[A-Za-z0-9]+}`)** so static assets (`/index.html`, `/favicon.ico`) are never intercepted by the redirect endpoint.

## Tech Stack

- **Backend:** Java 17, Spring Boot 4.2, Spring Web MVC, Spring Data JPA, Spring Data Redis
- **Database & Migrations:** PostgreSQL, Flyway
- **Frontend:** Vanilla HTML/CSS/JS (`src/main/resources/static/index.html`)
- **Infrastructure:** Docker Compose (`compose.yaml`)

## Running Locally

### Prerequisites
- Java 17+
- Docker (for Spring Boot Docker Compose integration with PostgreSQL and Redis)

### Start the Application
```bash
./gradlew bootRun
```
Spring Boot will automatically start the PostgreSQL and Redis containers from `compose.yaml`, run the Flyway migration, and serve the app at **`http://localhost:8080`**.

### Run Tests
```bash
./gradlew test
```

## API

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/shorten` | Form param `longUrl` → returns `201 Created` with the 8-char code (or `400 Bad Request` with reason) |
| `GET` | `/{code}` | Redirects (`302 Found`) to the original URL, or `404 Not Found` |
