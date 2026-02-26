# 🚌 India Public Transport Tracker

Production-ready MVP for tracking public transport across **10 major Indian cities** using static GTFS feeds.

Built with **Java Spring Boot**, **PostgreSQL**, **Python GTFS ingestion**, and **Telegram/Discord** notification support. Designed for **~35M stop_times** and **~60M total rows**.

---

## Architecture

```
┌─────────────┐     ┌──────────────────────┐     ┌─────────────────┐
│  REST Client │────▶│  Spring Boot API      │────▶│  PostgreSQL     │
│  / Frontend  │     │  (Controllers/Service) │     │  (Cloud SQL)    │
└─────────────┘     └──────────┬───────────┘     └────────▲────────┘
                               │                          │
                    ┌──────────▼───────────┐    ┌─────────┴────────┐
                    │  Notification         │    │  Python GTFS     │
                    │  Scheduler (60s)      │    │  Ingestion       │
                    └──────┬───────┬───────┘    │  (Bulk COPY)     │
                           │       │            └──────────────────┘
                    ┌──────▼┐  ┌───▼────┐
                    │Telegram│  │Discord │
                    │Bot API │  │Webhook │
                    └────────┘  └────────┘
```

## Features

- **REST API** — Cities, routes, stops, and schedule lookup with pagination
- **GTFS Ingestion** — Python script with `COPY`-based bulk loading (~35M rows)
- **Notifications** — Scheduled alerts via Telegram and Discord with quiet hours and deduplication
- **Dockerized** — Multi-stage builds, Docker Compose for local dev
- **GCP Ready** — Cloud SQL, Cloud Run, Compute Engine deployment guides

## Tech Stack

| Component | Technology |
|-----------|------------|
| Backend | Java 21, Spring Boot 3.4.3 |
| Database | PostgreSQL 16 |
| Ingestion | Python 3.12, psycopg2 |
| Notifications | Telegram Bot API, Discord Webhooks |
| Containerization | Docker, Docker Compose |
| Cloud | GCP Cloud SQL, Cloud Run |

## Quick Start

### Local Development

```bash
# Start PostgreSQL and backend
docker-compose up -d

# Verify API
curl http://localhost:8080/api/cities
```

### Ingest GTFS Data

```bash
# Run ingestion for a city (example: Delhi)
docker-compose run --rm ingestion \
    --gtfs-url "https://otd.delhi.gov.in/data/static/GTFS.zip" \
    --city "Delhi" \
    --transport-id 1
```

First, add the city to the database:

```sql
INSERT INTO transports (city_name, agency_name, gtfs_url)
VALUES ('Delhi', 'Delhi Transport Corporation', 'https://otd.delhi.gov.in/data/static/GTFS.zip');
```

## API Endpoints

### Public Transport Data

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/cities` | List all supported cities |
| `GET` | `/api/routes?city=Delhi` | Routes for a city (paginated) |
| `GET` | `/api/stops?city=Delhi` | Stops for a city (paginated) |
| `GET` | `/api/schedule/route/{id}` | Schedule by route (paginated) |
| `GET` | `/api/schedule/stop/{id}` | Schedule by stop (paginated) |

### User & Subscriptions

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/users` | Create user |
| `POST` | `/api/subscriptions` | Subscribe to a stop |
| `GET` | `/api/subscriptions/{userId}` | Get user subscriptions |
| `DELETE` | `/api/subscriptions/{id}` | Delete a subscription |

## Project Structure

```
india-public-transport/
├── src/main/java/com/transport/india/
│   ├── IndiaTransportApplication.java
│   ├── controller/          # REST endpoints
│   ├── service/             # Business logic
│   ├── repository/          # Data access (JPA)
│   ├── model/               # Entity classes
│   ├── dto/                 # Request/response DTOs
│   ├── notification/        # Telegram & Discord
│   └── scheduler/           # Notification scheduler
├── src/main/resources/
│   ├── schema.sql           # Database DDL
│   └── application.yml      # Configuration
├── ingestion/
│   ├── ingest_gtfs.py       # GTFS bulk loader
│   ├── requirements.txt
│   ├── Dockerfile
│   └── README.md
├── Dockerfile               # Backend multi-stage build
├── docker-compose.yml       # Local development
├── GCP_DEPLOYMENT.md        # Cloud deployment guide
└── pom.xml
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/transport` | JDBC URL |
| `DB_USERNAME` | `transport` | DB user |
| `DB_PASSWORD` | `transport` | DB password |
| `DB_POOL_MAX` | `20` | HikariCP max pool |
| `TELEGRAM_BOT_TOKEN` | — | Telegram bot token |
| `DISCORD_WEBHOOK_URL` | — | Discord webhook |
| `NOTIFICATION_ENABLED` | `true` | Enable scheduler |

## Database

PostgreSQL schema with 9 tables, optimized for scale:

- **Composite index** on `stop_times(trip_id, stop_sequence)` for ordered stop lookups
- **Index** on `stop_times(stop_id, arrival_time)` for notification queries
- **`arrival_time`** stored as `INTEGER` (seconds from midnight) for fast range scans
- See [`schema.sql`](src/main/resources/schema.sql) for full DDL

## Deployment

See [GCP_DEPLOYMENT.md](GCP_DEPLOYMENT.md) for full instructions covering:

- Cloud SQL PostgreSQL setup (`db-custom-2-8192`, 100GB SSD)
- Cloud Run deployment
- Compute Engine alternative
- Security best practices (Secret Manager, IAM, SSL)

## License

MIT
