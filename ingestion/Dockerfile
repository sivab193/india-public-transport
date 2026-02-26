FROM python:3.12-slim

WORKDIR /app

# Install dependencies
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Copy script
COPY ingest_gtfs.py .

ENTRYPOINT ["python", "ingest_gtfs.py"]
