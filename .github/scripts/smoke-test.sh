#!/bin/sh
# Smoke test of the production images: builds them and starts the backend image against a real
# PostgreSQL with pgvector, as on the server. A dependency missing from the jar, or a broken
# Dockerfile, fails here instead of in production. The tests do not catch these, because they
# run with the test classpath and without the images.
set -eu

cleanup() {
  status=$?
  if [ "$status" -ne 0 ]; then
    echo "--- backend log, without the stack frames" >&2
    docker logs smoke-backend 2>&1 | grep -vE '^[[:space:]]+at |common frames omitted' | tail -n 80 >&2 || true
    echo "--- health" >&2
    curl -s http://localhost:8080/actuator/health >&2 || true
  fi
  docker rm -f smoke-backend smoke-db >/dev/null 2>&1 || true
  docker network rm smoke >/dev/null 2>&1 || true
  exit "$status"
}
trap cleanup EXIT

echo "Building the images"
docker build -q -t smoke-backup deploy/backup >/dev/null
docker build -q -t smoke-backend backend >/dev/null

docker network create smoke >/dev/null
docker run -d --name smoke-db --network smoke \
  -e POSTGRES_DB=openfinance -e POSTGRES_USER=openfinance -e POSTGRES_PASSWORD=smoke \
  pgvector/pgvector:0.8.0-pg17 >/dev/null

# Through TCP, so it only answers after the initialization of the database has finished
echo "Waiting for the database"
for _ in $(seq 1 30); do
  if docker exec smoke-db pg_isready -h 127.0.0.1 -U openfinance -d openfinance >/dev/null 2>&1; then
    break
  fi
  sleep 2
done

echo "Starting the backend image"
docker run -d --name smoke-backend --network smoke -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://smoke-db:5432/openfinance \
  -e DB_USER=openfinance \
  -e DB_PASSWORD=smoke \
  -e JWT_SECRET=smoke-test-secret-with-more-than-32-bytes-000 \
  -e ANTHROPIC_API_KEY=smoke-test-key-not-used \
  -e OPENFINANCE_INGESTION_CRON=- \
  smoke-backend >/dev/null

echo "Waiting for the backend to be healthy"
for _ in $(seq 1 60); do
  if curl -fs http://localhost:8080/actuator/health | grep -q '"status":"UP"'; then
    curl -fs -o /dev/null http://localhost:8080/v3/api-docs
    echo "Smoke test passed: the backend started and answers"
    exit 0
  fi
  sleep 3
done

echo "The backend did not become healthy" >&2
exit 1
