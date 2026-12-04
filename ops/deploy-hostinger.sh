#!/usr/bin/env bash
set -Eeuo pipefail

CONTAINER="praisomart-backend"
IMAGE="praisomart-backend:production"
ENV_FILE="/root/praisomart-production.env"
MIGRATION_FILE="ops/migrations/2026-12-04-product-code.sql"
TIMESTAMP="$(date +%Y%m%d-%H%M%S)"
OLD_CONTAINER="${CONTAINER}-previous-${TIMESTAMP}"
WORK_DIR="$(mktemp -d /tmp/praisomart-deploy.XXXXXX)"

STOPPED_OLD=0
RENAMED_OLD=0
NEW_STARTED=0

rollback() {
  local code="$?"
  trap - ERR
  set +e

  echo "Deployment failed. Restoring the previous backend..."

  if [ "$RENAMED_OLD" -eq 1 ]; then
    if docker container inspect "$CONTAINER" >/dev/null 2>&1; then
      docker rm -f "$CONTAINER" >/dev/null 2>&1
    fi
    if docker container inspect "$OLD_CONTAINER" >/dev/null 2>&1; then
      docker rename "$OLD_CONTAINER" "$CONTAINER"
      docker start "$CONTAINER"
    fi
  elif [ "$STOPPED_OLD" -eq 1 ]; then
    docker start "$CONTAINER"
  fi

  rm -rf "$WORK_DIR"
  echo "Rollback attempt finished. Previous container name: ${OLD_CONTAINER}"
  exit "$code"
}
trap rollback ERR

fail() {
  echo "ERROR: $*" >&2
  return 1
}

[ "$(id -u)" -eq 0 ] || fail "Run this script as root."
command -v docker >/dev/null 2>&1 || fail "Docker is not installed."
command -v curl >/dev/null 2>&1 || fail "curl is required."
command -v tar >/dev/null 2>&1 || fail "tar is required."
command -v unzip >/dev/null 2>&1 || fail "unzip is required."
[ -f "$ENV_FILE" ] || fail "Production environment file is missing: $ENV_FILE"
[ -f "$MIGRATION_FILE" ] || fail "Product-code migration file is missing."
[ -f "Dockerfile" ] || fail "Run this script from the repository root; Dockerfile is missing."
[ -f "pom.xml" ] || fail "Run this script from the repository root; pom.xml is missing."

chmod 600 "$ENV_FILE"

grep -q '^SPRING_PROFILES_ACTIVE=prod$' "$ENV_FILE" || fail "Production profile is not set in the existing env file."
grep -q '^JWT_SECRET=.' "$ENV_FILE" || fail "JWT_SECRET is missing from the existing env file."
grep -q '^RAZORPAY_KEY_ID=rzp_live_' "$ENV_FILE" || fail "Existing env file does not contain a live Razorpay key ID."
grep -q '^RAZORPAY_KEY_SECRET=.' "$ENV_FILE" || fail "Razorpay secret is missing from the existing env file."

docker container inspect "$CONTAINER" >/dev/null 2>&1 || fail "Expected production container '$CONTAINER' was not found."

DATA_VOLUME="$(docker inspect --format '{{range .Mounts}}{{if eq .Destination "/app/data"}}{{.Name}}{{end}}{{end}}' "$CONTAINER")"
UPLOADS_VOLUME="$(docker inspect --format '{{range .Mounts}}{{if eq .Destination "/app/uploads"}}{{.Name}}{{end}}{{end}}' "$CONTAINER")"
DATA_PATH="$(docker inspect --format '{{range .Mounts}}{{if eq .Destination "/app/data"}}{{.Source}}{{end}}{{end}}' "$CONTAINER")"
NETWORKS="$(docker inspect --format '{{range $name, $value := .NetworkSettings.Networks}}{{$name}} {{end}}' "$CONTAINER")"

[ -n "$DATA_VOLUME" ] || fail "Production /app/data is not backed by a named Docker volume."
[ -n "$UPLOADS_VOLUME" ] || fail "Production /app/uploads is not backed by a named Docker volume."
[ -d "$DATA_PATH" ] || fail "Production database volume path is unavailable."
[ -f "$DATA_PATH/paisomart_db.mv.db" ] || fail "Expected H2 database file was not found in the existing data volume."
[[ " $NETWORKS " == *" bridge "* ]] || fail "Production container is not attached to the expected bridge network."

if grep -q '^SPRING_DATASOURCE_URL=.' "$ENV_FILE"; then
  DB_URL_ENV="$(sed -n 's/^SPRING_DATASOURCE_URL=//p' "$ENV_FILE" | tail -n 1)"
  [[ "$DB_URL_ENV" == jdbc:h2:file:./data/paisomart_db* ]] || fail "Custom datasource URL detected; automatic migration is restricted to the verified production H2 file."
fi

DB_USER="$(sed -n 's/^SPRING_DATASOURCE_USERNAME=//p' "$ENV_FILE" | tail -n 1)"
DB_PASSWORD="$(sed -n 's/^SPRING_DATASOURCE_PASSWORD=//p' "$ENV_FILE" | tail -n 1)"
[ -n "$DB_USER" ] || DB_USER="sa"

echo "Checking the existing production API..."
curl -fsS --max-time 10 http://127.0.0.1:8080/api/health >/dev/null

echo "Building the coordinated production backend image..."
docker build --pull -t "$IMAGE" .

echo "Preparing the H2 migration runner from the new application JAR..."
TEMP_CONTAINER="$(docker create "$IMAGE")"
docker cp "$TEMP_CONTAINER:/app/app.jar" "$WORK_DIR/app.jar"
docker rm "$TEMP_CONTAINER" >/dev/null

unzip -Z1 "$WORK_DIR/app.jar" > "$WORK_DIR/jar-entries.txt"
H2_ENTRY="$(grep -E '^BOOT-INF/lib/h2-[^/]+\.jar$' "$WORK_DIR/jar-entries.txt" | head -n 1 || true)"
[ -n "$H2_ENTRY" ] || fail "The backend JAR does not contain the H2 migration driver."
unzip -p "$WORK_DIR/app.jar" "$H2_ENTRY" > "$WORK_DIR/h2.jar"
[ -s "$WORK_DIR/h2.jar" ] || fail "Could not extract the H2 migration driver."

echo "Stopping the application briefly so the database backup is consistent..."
docker stop --time 30 "$CONTAINER" >/dev/null
STOPPED_OLD=1

BACKUP_FILE="/root/praisomart-data-backup-$TIMESTAMP.tar.gz"
echo "Backing up the existing database volume to $BACKUP_FILE..."
tar -czf "$BACKUP_FILE" -C "$DATA_PATH" .
chmod 600 "$BACKUP_FILE"
tar -tzf "$BACKUP_FILE" >/dev/null

DB_URL="jdbc:h2:file:/db/paisomart_db;MODE=PostgreSQL;AUTO_SERVER=FALSE;INIT=CREATE SCHEMA IF NOT EXISTS paisomart_auth"
JAVA_IMAGE="eclipse-temurin:17-jre"

echo "Applying the idempotent product-code migration..."
docker run --rm --network none \
  -v "$DATA_PATH:/db" \
  -v "$WORK_DIR/h2.jar:/h2.jar:ro" \
  -v "$PWD/$MIGRATION_FILE:/migration.sql:ro" \
  "$JAVA_IMAGE" \
  java -cp /h2.jar org.h2.tools.RunScript \
    -url "$DB_URL" -user "$DB_USER" -password "$DB_PASSWORD" -script /migration.sql

echo "Verifying that every product now has a code..."
docker run --rm --network none \
  -v "$DATA_PATH:/db" \
  -v "$WORK_DIR/h2.jar:/h2.jar:ro" \
  "$JAVA_IMAGE" \
  java -cp /h2.jar org.h2.tools.Shell \
    -url "$DB_URL" -user "$DB_USER" -password "$DB_PASSWORD" \
    -sql "SELECT COUNT(*) AS TOTAL_PRODUCTS, COUNT(PRODUCT_CODE) AS PRODUCTS_WITH_CODES FROM PAISOMART_AUTH.PRODUCTS;"

echo "Preserving the previous production container as $OLD_CONTAINER..."
docker rename "$CONTAINER" "$OLD_CONTAINER"
RENAMED_OLD=1

echo "Starting the coordinated production backend..."
docker run -d \
  --name "$CONTAINER" \
  --restart unless-stopped \
  --network bridge \
  -p 127.0.0.1:8080:8080 \
  --env-file "$ENV_FILE" \
  -v "$DATA_VOLUME:/app/data" \
  -v "$UPLOADS_VOLUME:/app/uploads" \
  "$IMAGE" >/dev/null
NEW_STARTED=1

echo "Waiting for the database-backed health endpoint..."
HEALTHY=0
for attempt in $(seq 1 45); do
  if curl -fsS --max-time 5 http://127.0.0.1:8080/api/health > "$WORK_DIR/health.json"; then
    if grep -q '"status"[[:space:]]*:[[:space:]]*"UP"' "$WORK_DIR/health.json" &&
       grep -q '"database"[[:space:]]*:[[:space:]]*"UP"' "$WORK_DIR/health.json"; then
      HEALTHY=1
      break
    fi
  fi
  sleep 2
done

[ "$HEALTHY" -eq 1 ] || fail "New backend did not become healthy. Automatic rollback will run."

trap - ERR
rm -rf "$WORK_DIR"

echo
echo "DEPLOYMENT SUCCESSFUL"
echo "Health: database UP, application UP"
echo "Image: $IMAGE"
echo "Previous container retained: $OLD_CONTAINER"
echo "Database backup retained: $BACKUP_FILE"
echo "Uploads volume preserved: $UPLOADS_VOLUME"
