#!/usr/bin/env bash
set -Eeuo pipefail

CONTAINER="praisomart-backend"
IMAGE="praisomart-backend:production"
ENV_FILE="/root/praisomart-production.env"
TIMESTAMP="$(date +%Y%m%d-%H%M%S)"
OLD_CONTAINER="${CONTAINER}-previous-${TIMESTAMP}"
FAILED_CONTAINER="${CONTAINER}-failed-${TIMESTAMP}"
WORK_DIR="$(mktemp -d /tmp/praisomart-deploy.XXXXXX)"

STOPPED_OLD=0
RENAMED_OLD=0
TEMP_CONTAINER=""

cleanup() {
  if [ -n "${TEMP_CONTAINER}" ]; then
    docker rm -f "${TEMP_CONTAINER}" >/dev/null 2>&1 || true
  fi
  rm -rf "${WORK_DIR}"
}

rollback() {
  local code="$?"
  trap - ERR
  set +e
  echo "Deployment failed. Attempting automatic rollback..."

  if [ "$RENAMED_OLD" -eq 1 ]; then
    if docker container inspect "$CONTAINER" >/dev/null 2>&1; then
      docker stop --time 20 "$CONTAINER" >/dev/null 2>&1 || true
      docker rename "$CONTAINER" "$FAILED_CONTAINER" >/dev/null 2>&1 || docker rm -f "$CONTAINER" >/dev/null 2>&1
    fi
    if docker container inspect "$OLD_CONTAINER" >/dev/null 2>&1; then
      docker rename "$OLD_CONTAINER" "$CONTAINER"
      docker start "$CONTAINER"
    fi
  elif [ "$STOPPED_OLD" -eq 1 ]; then
    docker start "$CONTAINER" >/dev/null 2>&1 || true
  fi

  cleanup
  echo "Rollback attempt finished. Previous container: $OLD_CONTAINER"
  echo "Failed container retained for log inspection: $FAILED_CONTAINER"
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
command -v python3 >/dev/null 2>&1 || fail "python3 is required."
[ -f "$ENV_FILE" ] || fail "Production environment file is missing."
[ -f "Dockerfile" ] && [ -f "pom.xml" ] || fail "Run this script from the repository root."

chmod 600 "$ENV_FILE"
grep -q '^SPRING_PROFILES_ACTIVE=prod$' "$ENV_FILE" || fail "Production profile is not set."
grep -q '^JWT_SECRET=.' "$ENV_FILE" || fail "JWT_SECRET is missing."
grep -q '^RAZORPAY_KEY_ID=rzp_live_' "$ENV_FILE" || fail "Production Razorpay key ID is not live."
grep -q '^RAZORPAY_KEY_SECRET=.' "$ENV_FILE" || fail "Razorpay secret is missing."

docker container inspect "$CONTAINER" >/dev/null 2>&1 || fail "Production container '$CONTAINER' was not found."

DATA_VOLUME="$(docker inspect --format '{{range .Mounts}}{{if eq .Destination "/app/data"}}{{.Name}}{{end}}{{end}}' "$CONTAINER")"
UPLOADS_VOLUME="$(docker inspect --format '{{range .Mounts}}{{if eq .Destination "/app/uploads"}}{{.Name}}{{end}}{{end}}' "$CONTAINER")"
DATA_PATH="$(docker inspect --format '{{range .Mounts}}{{if eq .Destination "/app/data"}}{{.Source}}{{end}}{{end}}' "$CONTAINER")"
NETWORKS="$(docker inspect --format '{{range $name, $value := .NetworkSettings.Networks}}{{$name}} {{end}}' "$CONTAINER")"

[ -n "$DATA_VOLUME" ] || fail "Production /app/data is not a named Docker volume."
[ -n "$UPLOADS_VOLUME" ] || fail "Production /app/uploads is not a named Docker volume."
[ -d "$DATA_PATH" ] || fail "Production database volume path is unavailable."
[ -f "$DATA_PATH/paisomart_db.mv.db" ] || fail "Expected existing H2 database was not found."
[[ " $NETWORKS " == *" bridge "* ]] || fail "Production container is not on the expected bridge network."

if grep -q '^SPRING_DATASOURCE_URL=.' "$ENV_FILE"; then
  DB_URL_ENV="$(sed -n 's/^SPRING_DATASOURCE_URL=//p' "$ENV_FILE" | tail -n 1)"
  [[ "$DB_URL_ENV" == jdbc:h2:file:./data/paisomart_db* ]] || fail "Unexpected datasource URL; refusing to replace production."
fi

echo "Checking whether the current production API is healthy..."
if curl -fsS --max-time 5 http://127.0.0.1:8080/api/health >/dev/null 2>&1; then
  echo "Current API is healthy."
else
  echo "Current API is unhealthy; continuing with the recovery build."
fi

echo "Building the coordinated production backend image..."
docker build --pull -t "$IMAGE" .

echo "Verifying production profile settings inside the built JAR..."
TEMP_CONTAINER="$(docker create "$IMAGE")"
docker cp "$TEMP_CONTAINER:/app/app.jar" "$WORK_DIR/app.jar" >/dev/null
docker rm "$TEMP_CONTAINER" >/dev/null
TEMP_CONTAINER=""

unzip -p "$WORK_DIR/app.jar" BOOT-INF/classes/application-prod.yml > "$WORK_DIR/application-prod.yml"
grep -Eq 'ddl-auto:[[:space:]]*update' "$WORK_DIR/application-prod.yml" || fail "Production profile does not enable additive schema updates."
grep -Eq 'enabled:[[:space:]]*false' "$WORK_DIR/application-prod.yml" || fail "Production H2 console is not disabled."
grep -Eq 'mode:[[:space:]]*never' "$WORK_DIR/application-prod.yml" || fail "Production SQL seed initialization is not disabled."

echo "Stopping production briefly for a consistent database backup..."
docker stop --time 30 "$CONTAINER" >/dev/null
STOPPED_OLD=1

BACKUP_FILE="/root/praisomart-data-backup-$TIMESTAMP.tar.gz"
echo "Backing up the existing database to $BACKUP_FILE..."
tar -czf "$BACKUP_FILE" -C "$DATA_PATH" .
chmod 600 "$BACKUP_FILE"
tar -tzf "$BACKUP_FILE" >/dev/null

echo "Preserving the previous production container as $OLD_CONTAINER..."
docker rename "$CONTAINER" "$OLD_CONTAINER"
RENAMED_OLD=1

echo "Starting the updated backend with the existing production credentials and data volumes..."
docker run -d \
  --name "$CONTAINER" \
  --restart unless-stopped \
  --network bridge \
  -p 127.0.0.1:8080:8080 \
  --env-file "$ENV_FILE" \
  -e SPRING_SQL_INIT_MODE=never \
  -v "$DATA_VOLUME:/app/data" \
  -v "$UPLOADS_VOLUME:/app/uploads" \
  "$IMAGE" >/dev/null

echo "Waiting for application and database health..."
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
[ "$HEALTHY" -eq 1 ] || fail "Updated backend did not become healthy."

echo "Verifying product codes are populated in the database-backed product API..."
curl -fsS --max-time 15 \
  'http://127.0.0.1:8080/api/products?page=0&sizePage=100' \
  > "$WORK_DIR/products.json"

python3 - "$WORK_DIR/products.json" <<'PY'
import json, sys
with open(sys.argv[1], encoding="utf-8") as f:
    data = json.load(f)
products = data.get("content", []) if isinstance(data, dict) else []
if not products:
    raise SystemExit("Product API returned no products; refusing to call deployment complete.")
missing = [p.get("id") for p in products if not p.get("productCode")]
if missing:
    raise SystemExit("Some returned products still have no productCode: " + ", ".join(map(str, missing)))
print(f"Verified {len(products)} returned products have persisted product codes.")
PY

trap - ERR
cleanup

echo
echo "DEPLOYMENT SUCCESSFUL"
echo "Health: application UP, database UP"
echo "Image: $IMAGE"
echo "Previous container retained: $OLD_CONTAINER"
echo "Database backup retained: $BACKUP_FILE"
echo "Existing data volume preserved: $DATA_VOLUME"
echo "Existing uploads volume preserved: $UPLOADS_VOLUME"
