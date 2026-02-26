# GCP Deployment Guide

## 1. Cloud SQL (PostgreSQL)

### Create Instance

```bash
gcloud sql instances create transport-db \
    --database-version=POSTGRES_16 \
    --tier=db-custom-2-8192 \
    --storage-size=100GB \
    --storage-type=SSD \
    --region=asia-south1 \
    --availability-type=zonal \
    --backup-start-time=03:00 \
    --storage-auto-increase

# Create database
gcloud sql databases create transport --instance=transport-db

# Create user
gcloud sql users create transport \
    --instance=transport-db \
    --password=YOUR_SECURE_PASSWORD
```

### Apply Schema

```bash
# Connect via Cloud SQL Auth proxy
cloud-sql-proxy --port 5432 PROJECT_ID:asia-south1:transport-db &

psql -h 127.0.0.1 -U transport -d transport -f src/main/resources/schema.sql
```

---

## 2. Deploy Backend to Cloud Run

### Build & Push Container

```bash
# Configure Docker for GCR
gcloud auth configure-docker

# Build and push
docker build -t gcr.io/PROJECT_ID/transport-backend .
docker push gcr.io/PROJECT_ID/transport-backend
```

### Deploy

```bash
gcloud run deploy transport-backend \
    --image=gcr.io/PROJECT_ID/transport-backend \
    --platform=managed \
    --region=asia-south1 \
    --port=8080 \
    --memory=1Gi \
    --cpu=2 \
    --min-instances=0 \
    --max-instances=5 \
    --allow-unauthenticated \
    --add-cloudsql-instances=PROJECT_ID:asia-south1:transport-db \
    --set-env-vars="\
DB_URL=jdbc:postgresql:///transport?cloudSqlInstance=PROJECT_ID:asia-south1:transport-db&socketFactory=com.google.cloud.sql.postgres.SocketFactory,\
DB_USERNAME=transport,\
DB_PASSWORD=YOUR_SECURE_PASSWORD,\
DB_POOL_MAX=10,\
TELEGRAM_BOT_TOKEN=YOUR_BOT_TOKEN,\
DISCORD_WEBHOOK_URL=YOUR_WEBHOOK_URL,\
NOTIFICATION_ENABLED=true"
```

> **Note**: For Cloud Run, add the Cloud SQL JDBC socket factory dependency to `pom.xml`:
> ```xml
> <dependency>
>     <groupId>com.google.cloud.sql</groupId>
>     <artifactId>postgres-socket-factory</artifactId>
>     <version>1.15.0</version>
> </dependency>
> ```

---

## 3. Alternative: Compute Engine VM

### Create VM

```bash
gcloud compute instances create transport-vm \
    --zone=asia-south1-a \
    --machine-type=e2-medium \
    --image-family=cos-stable \
    --image-project=cos-cloud \
    --tags=http-server \
    --scopes=cloud-platform
```

### Setup on VM

```bash
# SSH into the VM
gcloud compute ssh transport-vm --zone=asia-south1-a

# Pull and run the container
docker pull gcr.io/PROJECT_ID/transport-backend
docker run -d \
    --name transport-backend \
    -p 8080:8080 \
    -e DB_URL="jdbc:postgresql://CLOUD_SQL_IP:5432/transport" \
    -e DB_USERNAME=transport \
    -e DB_PASSWORD=YOUR_SECURE_PASSWORD \
    gcr.io/PROJECT_ID/transport-backend
```

### Firewall

```bash
gcloud compute firewall-rules create allow-http \
    --allow=tcp:8080 \
    --target-tags=http-server
```

---

## 4. Run GTFS Ingestion on GCP

```bash
# Build ingestion image
docker build -t gcr.io/PROJECT_ID/transport-ingestion ./ingestion
docker push gcr.io/PROJECT_ID/transport-ingestion

# Run as a Cloud Run job (one-shot)
gcloud run jobs create ingest-delhi \
    --image=gcr.io/PROJECT_ID/transport-ingestion \
    --region=asia-south1 \
    --memory=2Gi \
    --task-timeout=30m \
    --add-cloudsql-instances=PROJECT_ID:asia-south1:transport-db \
    --set-env-vars="\
DB_HOST=/cloudsql/PROJECT_ID:asia-south1:transport-db,\
DB_NAME=transport,\
DB_USER=transport,\
DB_PASSWORD=YOUR_SECURE_PASSWORD" \
    --args="--gtfs-url,https://otd.delhi.gov.in/data/static/GTFS.zip,--city,Delhi,--transport-id,1"

gcloud run jobs execute ingest-delhi --region=asia-south1
```

---

## 5. Security Best Practices

| Practice | Recommendation |
|---|---|
| **Secrets** | Use Secret Manager for DB passwords and API tokens |
| **Network** | Use private IP for Cloud SQL; restrict with VPC connector |
| **IAM** | Grant only `cloudsql.client` role to the service account |
| **SSL** | Enforce SSL connections to Cloud SQL |
| **Updates** | Enable automatic maintenance windows |
| **Monitoring** | Set up Cloud Monitoring alerts for DB CPU, connections, and disk |
| **Backups** | Enable automated backups with point-in-time recovery |

### Use Secret Manager

```bash
# Store password
echo -n "YOUR_SECURE_PASSWORD" | \
    gcloud secrets create db-password --data-file=-

# Reference in Cloud Run
gcloud run services update transport-backend \
    --update-secrets=DB_PASSWORD=db-password:latest
```
