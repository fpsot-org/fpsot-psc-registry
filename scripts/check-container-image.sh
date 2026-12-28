#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# CAP-607 and CAP-308: checks a prod image of the reference assembly in Podman, then starts it
# beside PostgreSQL. The image must carry the OCI labels, run as a user other than root, become
# ready, answer 404 on the fixture routes and refuse an anonymous call to the API. Nothing is
# pushed anywhere.
# Usage: check-container-image.sh IMAGE POSTGRES_IMAGE
set -euo pipefail

image="${1:?usage: check-container-image.sh IMAGE POSTGRES_IMAGE}"
postgres="${2:?usage: check-container-image.sh IMAGE POSTGRES_IMAGE}"
net="fpsot-image-check-$$"
password="image-check-$$"

labels="$(podman image inspect --format '{{json .Labels}}' "$image")"
for key in source revision version licenses; do
  jq -e --arg k "org.opencontainers.image.$key" 'has($k)' <<<"$labels" >/dev/null \
    || { echo "$image has no label org.opencontainers.image.$key"; exit 1; }
done
if jq -e 'has("org.fpsot.psc.registry.build")' <<<"$labels" >/dev/null; then
  echo "$image carries the label of a test build"
  exit 1
fi
user="$(podman image inspect --format '{{.Config.User}}' "$image")"
case "$user" in '' | 0 | root | 0:* | root:*) echo "$image runs as root ('$user')"; exit 1 ;; esac
echo "$image: labels present, user $user"

cleanup() {
  podman rm -f "$net-app" "$net-db" >/dev/null 2>&1 || true
  podman network rm "$net" >/dev/null 2>&1 || true
}
trap cleanup EXIT

podman network create "$net" >/dev/null
podman run -d --name "$net-db" --network "$net" \
  -e POSTGRES_USER=registry -e POSTGRES_PASSWORD="$password" -e POSTGRES_DB=registry \
  "$postgres" >/dev/null
for _ in $(seq 1 60); do
  podman exec "$net-db" pg_isready -U registry -d registry >/dev/null 2>&1 && break
  sleep 1
done
podman exec "$net-db" pg_isready -U registry -d registry

podman run -d --name "$net-app" --network "$net" -p 127.0.0.1::8080 -p 127.0.0.1::9000 \
  -e REGISTRY_DB_URL="jdbc:postgresql://$net-db:5432/registry" \
  -e REGISTRY_DB_PASSWORD="$password" \
  -e QUARKUS_FLYWAY_REGISTRY_MIGRATE_AT_START=true \
  -e QUARKUS_FLYWAY_NOTICE_MIGRATE_AT_START=true \
  -e FPSOT_APP_FIXTURES=true \
  "$image" >/dev/null
api="$(podman port "$net-app" 8080 | head -n 1)"
mgmt="$(podman port "$net-app" 9000 | head -n 1)"

ready=""
for _ in $(seq 1 90); do
  if curl -fsS "http://$mgmt/q/health/ready" >/dev/null 2>&1; then
    ready=yes
    break
  fi
  sleep 1
done
if [[ -z "$ready" ]]; then
  podman logs "$net-app" | tail -n 50
  echo "$image did not become ready"
  exit 1
fi
echo "$image: ready"

for path in /registry/test/clock /registry/test/salts; do
  code="$(curl -s -o /dev/null -w '%{http_code}' "http://$api$path")"
  [[ "$code" == 404 ]] || { echo "$path answered $code, not 404"; exit 1; }
done
echo "$image: the fixture routes answer 404"

# REG-025: the prod build has no authentication mechanism, so the API refuses an anonymous call.
code="$(curl -s -o /dev/null -w '%{http_code}' "http://$api/registry/v1/registers/pleasure-craft-licenses/chain")"
case "$code" in
  401 | 403) echo "$image: an anonymous call to the API answers $code" ;;
  *) echo "an anonymous call to the API answered $code, not 401 or 403"; exit 1 ;;
esac
