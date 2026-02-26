# GTFS Ingestion Script

Bulk-loads GTFS static feeds into the India Public Transport Tracker database.

## Prerequisites

- Python 3.10+
- PostgreSQL database with schema applied
- Network access to GTFS feed URL

## Setup

```bash
cd ingestion
pip install -r requirements.txt
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `transport` | Database name |
| `DB_USER` | `transport` | Database user |
| `DB_PASSWORD` | `transport` | Database password |

## Usage

```bash
# Ingest Mumbai BMTC feed
python ingest_gtfs.py \
    --gtfs-url "https://otd.delhi.gov.in/data/static/GTFS.zip" \
    --city "Delhi" \
    --transport-id 1

# With custom DB config
DB_HOST=10.0.0.5 DB_NAME=transport_prod \
python ingest_gtfs.py \
    --gtfs-url "https://example.com/mumbai-gtfs.zip" \
    --city "Mumbai" \
    --transport-id 2
```

## How It Works

1. Downloads GTFS zip from the provided URL
2. Extracts and validates required files (`stops.txt`, `routes.txt`, `trips.txt`, `stop_times.txt`, `calendar.txt`)
3. Creates temporary staging tables
4. Bulk-loads CSV data using PostgreSQL `COPY` (fast, handles millions of rows)
5. Converts `arrival_time`/`departure_time` from `HH:MM:SS` to seconds-from-midnight
6. Atomically swaps staging data into production tables within a single transaction
7. Resolves foreign key references (route_id, trip_id, stop_id) during the swap

## Supported Cities

Before ingesting, ensure the city exists in the `transports` table:

```sql
INSERT INTO transports (city_name, agency_name, gtfs_url)
VALUES ('Delhi', 'Delhi Transport Corporation', 'https://otd.delhi.gov.in/data/static/GTFS.zip');
```
