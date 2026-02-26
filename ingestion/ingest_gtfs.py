#!/usr/bin/env python3
"""
GTFS Feed Ingestion Script for India Public Transport Tracker.

Downloads, validates, and bulk-loads GTFS static feeds into PostgreSQL.
Uses staging tables + transactional swap for safe atomic ingestion.

Usage:
    python ingest_gtfs.py \
        --gtfs-url https://example.com/gtfs.zip \
        --city "Mumbai" \
        --transport-id 1
"""

import argparse
import csv
import io
import logging
import os
import sys
import tempfile
import time
import zipfile
from pathlib import Path

import psycopg2
import requests

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    datefmt="%Y-%m-%d %H:%M:%S",
)
logger = logging.getLogger(__name__)

REQUIRED_FILES = ["stops.txt", "routes.txt", "trips.txt", "stop_times.txt", "calendar.txt"]

# Database connection from environment
DB_CONFIG = {
    "host": os.getenv("DB_HOST", "localhost"),
    "port": int(os.getenv("DB_PORT", "5432")),
    "dbname": os.getenv("DB_NAME", "transport"),
    "user": os.getenv("DB_USER", "transport"),
    "password": os.getenv("DB_PASSWORD", "transport"),
}

# Staging table DDL
STAGING_TABLES = {
    "stg_stops": """
        CREATE TEMP TABLE stg_stops (
            gtfs_stop_id    VARCHAR(100),
            stop_name       VARCHAR(300),
            stop_lat        DOUBLE PRECISION,
            stop_lon        DOUBLE PRECISION,
            location_type   SMALLINT,
            parent_station  VARCHAR(100)
        ) ON COMMIT DROP
    """,
    "stg_routes": """
        CREATE TEMP TABLE stg_routes (
            gtfs_route_id    VARCHAR(100),
            route_short_name VARCHAR(100),
            route_long_name  VARCHAR(500),
            route_type       SMALLINT,
            route_color      VARCHAR(10)
        ) ON COMMIT DROP
    """,
    "stg_calendar": """
        CREATE TEMP TABLE stg_calendar (
            gtfs_service_id VARCHAR(100),
            monday          BOOLEAN,
            tuesday         BOOLEAN,
            wednesday       BOOLEAN,
            thursday        BOOLEAN,
            friday          BOOLEAN,
            saturday        BOOLEAN,
            sunday          BOOLEAN,
            start_date      DATE,
            end_date        DATE
        ) ON COMMIT DROP
    """,
    "stg_trips": """
        CREATE TEMP TABLE stg_trips (
            gtfs_trip_id    VARCHAR(100),
            gtfs_route_id   VARCHAR(100),
            gtfs_service_id VARCHAR(100),
            trip_headsign   VARCHAR(300),
            direction_id    SMALLINT
        ) ON COMMIT DROP
    """,
    "stg_stop_times": """
        CREATE TEMP TABLE stg_stop_times (
            gtfs_trip_id    VARCHAR(100),
            arrival_time    INTEGER,
            departure_time  INTEGER,
            gtfs_stop_id    VARCHAR(100),
            stop_sequence   INTEGER,
            pickup_type     SMALLINT,
            drop_off_type   SMALLINT
        ) ON COMMIT DROP
    """,
}


def time_to_seconds(time_str: str) -> int:
    """
    Convert GTFS time string (HH:MM:SS) to seconds from midnight.
    Handles times > 24:00:00 for overnight trips.
    """
    if not time_str or time_str.strip() == "":
        return 0
    parts = time_str.strip().split(":")
    if len(parts) != 3:
        return 0
    h, m, s = int(parts[0]), int(parts[1]), int(parts[2])
    return h * 3600 + m * 60 + s


def download_gtfs(url: str, dest_dir: str) -> str:
    """Download GTFS zip file and return path."""
    logger.info(f"Downloading GTFS feed from {url}")
    start = time.time()

    zip_path = os.path.join(dest_dir, "gtfs.zip")
    response = requests.get(url, stream=True, timeout=300)
    response.raise_for_status()

    total_size = 0
    with open(zip_path, "wb") as f:
        for chunk in response.iter_content(chunk_size=8192):
            f.write(chunk)
            total_size += len(chunk)

    elapsed = time.time() - start
    logger.info(f"Downloaded {total_size / (1024*1024):.1f} MB in {elapsed:.1f}s")
    return zip_path


def extract_and_validate(zip_path: str, dest_dir: str) -> dict:
    """Extract GTFS zip and validate required files exist."""
    logger.info("Extracting GTFS feed...")

    with zipfile.ZipFile(zip_path, "r") as z:
        z.extractall(dest_dir)

    files = {}
    for fname in REQUIRED_FILES:
        fpath = os.path.join(dest_dir, fname)
        if not os.path.exists(fpath):
            raise FileNotFoundError(f"Required GTFS file missing: {fname}")
        files[fname] = fpath
        size = os.path.getsize(fpath)
        logger.info(f"  {fname}: {size / (1024*1024):.2f} MB")

    return files


def copy_csv_to_staging(cursor, table_name: str, file_path: str,
                        columns: list, transform_fn=None):
    """
    Bulk load a CSV file into a staging table using COPY.
    Optionally transforms rows through transform_fn.
    """
    logger.info(f"Loading {file_path} into {table_name}...")
    start = time.time()
    row_count = 0

    # Read CSV and optionally transform, then COPY via StringIO buffer
    buffer = io.StringIO()

    with open(file_path, "r", encoding="utf-8-sig") as f:
        reader = csv.DictReader(f)
        for row in reader:
            if transform_fn:
                values = transform_fn(row)
            else:
                values = [row.get(col, "") for col in columns]

            buffer.write("\t".join(str(v) if v is not None else "" for v in values))
            buffer.write("\n")
            row_count += 1

    buffer.seek(0)

    col_str = ", ".join(columns)
    copy_sql = f"COPY {table_name} ({col_str}) FROM STDIN WITH (FORMAT text, DELIMITER E'\\t', NULL '')"
    cursor.copy_expert(copy_sql, buffer)

    elapsed = time.time() - start
    logger.info(f"  Loaded {row_count:,} rows into {table_name} in {elapsed:.1f}s")
    return row_count


def ingest(gtfs_url: str, city_name: str, transport_id: int):
    """Main ingestion pipeline."""
    total_start = time.time()
    stats = {}

    with tempfile.TemporaryDirectory() as tmpdir:
        # 1. Download
        zip_path = download_gtfs(gtfs_url, tmpdir)

        # 2. Extract & validate
        extract_dir = os.path.join(tmpdir, "extracted")
        os.makedirs(extract_dir)
        files = extract_and_validate(zip_path, extract_dir)

        # 3. Connect & load
        logger.info("Connecting to PostgreSQL...")
        conn = psycopg2.connect(**DB_CONFIG)

        try:
            with conn:
                with conn.cursor() as cur:
                    # Create staging tables
                    logger.info("Creating staging tables...")
                    for table_name, ddl in STAGING_TABLES.items():
                        cur.execute(ddl)

                    # Load stops
                    stats["stops"] = copy_csv_to_staging(
                        cur, "stg_stops", files["stops.txt"],
                        ["gtfs_stop_id", "stop_name", "stop_lat", "stop_lon",
                         "location_type", "parent_station"],
                        lambda row: [
                            row.get("stop_id", ""),
                            row.get("stop_name", ""),
                            row.get("stop_lat", ""),
                            row.get("stop_lon", ""),
                            row.get("location_type", "0") or "0",
                            row.get("parent_station", ""),
                        ]
                    )

                    # Load routes
                    stats["routes"] = copy_csv_to_staging(
                        cur, "stg_routes", files["routes.txt"],
                        ["gtfs_route_id", "route_short_name", "route_long_name",
                         "route_type", "route_color"],
                        lambda row: [
                            row.get("route_id", ""),
                            row.get("route_short_name", ""),
                            row.get("route_long_name", ""),
                            row.get("route_type", "3") or "3",
                            row.get("route_color", ""),
                        ]
                    )

                    # Load calendar
                    stats["calendar"] = copy_csv_to_staging(
                        cur, "stg_calendar", files["calendar.txt"],
                        ["gtfs_service_id", "monday", "tuesday", "wednesday",
                         "thursday", "friday", "saturday", "sunday",
                         "start_date", "end_date"],
                        lambda row: [
                            row.get("service_id", ""),
                            row.get("monday", "0"),
                            row.get("tuesday", "0"),
                            row.get("wednesday", "0"),
                            row.get("thursday", "0"),
                            row.get("friday", "0"),
                            row.get("saturday", "0"),
                            row.get("sunday", "0"),
                            f"{row.get('start_date', '20200101')[:4]}-{row.get('start_date', '20200101')[4:6]}-{row.get('start_date', '20200101')[6:8]}",
                            f"{row.get('end_date', '20301231')[:4]}-{row.get('end_date', '20301231')[4:6]}-{row.get('end_date', '20301231')[6:8]}",
                        ]
                    )

                    # Load trips
                    stats["trips"] = copy_csv_to_staging(
                        cur, "stg_trips", files["trips.txt"],
                        ["gtfs_trip_id", "gtfs_route_id", "gtfs_service_id",
                         "trip_headsign", "direction_id"],
                        lambda row: [
                            row.get("trip_id", ""),
                            row.get("route_id", ""),
                            row.get("service_id", ""),
                            row.get("trip_headsign", ""),
                            row.get("direction_id", "") or "",
                        ]
                    )

                    # Load stop_times (with time conversion)
                    stats["stop_times"] = copy_csv_to_staging(
                        cur, "stg_stop_times", files["stop_times.txt"],
                        ["gtfs_trip_id", "arrival_time", "departure_time",
                         "gtfs_stop_id", "stop_sequence", "pickup_type",
                         "drop_off_type"],
                        lambda row: [
                            row.get("trip_id", ""),
                            time_to_seconds(row.get("arrival_time", "0:0:0")),
                            time_to_seconds(row.get("departure_time", "0:0:0")),
                            row.get("stop_id", ""),
                            row.get("stop_sequence", "0"),
                            row.get("pickup_type", "0") or "0",
                            row.get("drop_off_type", "0") or "0",
                        ]
                    )

                    # 4. Swap staging → production (transactional)
                    logger.info("Swapping staging data into production tables...")

                    tid = transport_id

                    # Delete existing data for this transport (in FK order)
                    cur.execute("DELETE FROM notification_log WHERE subscription_id IN (SELECT id FROM subscriptions WHERE stop_id IN (SELECT id FROM stops WHERE transport_id = %s))", (tid,))
                    cur.execute("DELETE FROM stop_times WHERE trip_id IN (SELECT id FROM trips WHERE transport_id = %s)", (tid,))
                    cur.execute("DELETE FROM trips WHERE transport_id = %s", (tid,))
                    cur.execute("DELETE FROM calendar WHERE transport_id = %s", (tid,))
                    cur.execute("DELETE FROM stops WHERE transport_id = %s", (tid,))
                    cur.execute("DELETE FROM routes WHERE transport_id = %s", (tid,))

                    # Insert stops
                    cur.execute("""
                        INSERT INTO stops (transport_id, gtfs_stop_id, stop_name, stop_lat, stop_lon, location_type, parent_station)
                        SELECT %s, gtfs_stop_id, stop_name, stop_lat, stop_lon, location_type, parent_station
                        FROM stg_stops
                    """, (tid,))

                    # Insert routes
                    cur.execute("""
                        INSERT INTO routes (transport_id, gtfs_route_id, route_short_name, route_long_name, route_type, route_color)
                        SELECT %s, gtfs_route_id, route_short_name, route_long_name, route_type, route_color
                        FROM stg_routes
                    """, (tid,))

                    # Insert calendar
                    cur.execute("""
                        INSERT INTO calendar (transport_id, gtfs_service_id, monday, tuesday, wednesday, thursday, friday, saturday, sunday, start_date, end_date)
                        SELECT %s, gtfs_service_id, monday, tuesday, wednesday, thursday, friday, saturday, sunday, start_date, end_date
                        FROM stg_calendar
                    """, (tid,))

                    # Insert trips (resolve route_id and calendar_id)
                    cur.execute("""
                        INSERT INTO trips (transport_id, route_id, calendar_id, gtfs_trip_id, trip_headsign, direction_id)
                        SELECT %s, r.id, c.id, st.gtfs_trip_id, st.trip_headsign, st.direction_id
                        FROM stg_trips st
                        JOIN routes r ON r.gtfs_route_id = st.gtfs_route_id AND r.transport_id = %s
                        LEFT JOIN calendar c ON c.gtfs_service_id = st.gtfs_service_id AND c.transport_id = %s
                    """, (tid, tid, tid))

                    # Insert stop_times (resolve trip_id and stop_id)
                    cur.execute("""
                        INSERT INTO stop_times (trip_id, stop_id, arrival_time, departure_time, stop_sequence, pickup_type, drop_off_type)
                        SELECT t.id, s.id, sst.arrival_time, sst.departure_time, sst.stop_sequence, sst.pickup_type, sst.drop_off_type
                        FROM stg_stop_times sst
                        JOIN trips t ON t.gtfs_trip_id = sst.gtfs_trip_id AND t.transport_id = %s
                        JOIN stops s ON s.gtfs_stop_id = sst.gtfs_stop_id AND s.transport_id = %s
                    """, (tid, tid))

                    logger.info("Production swap complete.")

        finally:
            conn.close()

    total_elapsed = time.time() - total_start

    # Summary
    logger.info("=" * 60)
    logger.info(f"INGESTION COMPLETE for {city_name} (transport_id={transport_id})")
    logger.info(f"Total time: {total_elapsed:.1f}s")
    for table, count in stats.items():
        logger.info(f"  {table}: {count:,} rows")
    logger.info("=" * 60)


def main():
    parser = argparse.ArgumentParser(description="GTFS Feed Ingestion")
    parser.add_argument("--gtfs-url", required=True, help="URL to GTFS zip file")
    parser.add_argument("--city", required=True, help="City name")
    parser.add_argument("--transport-id", required=True, type=int,
                        help="Transport ID in the database")
    args = parser.parse_args()

    try:
        ingest(args.gtfs_url, args.city, args.transport_id)
    except Exception as e:
        logger.error(f"Ingestion failed: {e}", exc_info=True)
        sys.exit(1)


if __name__ == "__main__":
    main()
