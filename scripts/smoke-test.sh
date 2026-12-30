#!/usr/bin/env bash
set -euo pipefail

image="${1:?Usage: smoke-test.sh IMAGE [PLATFORM]}"
platform="${2:-linux/amd64}"
container_id=""
cleanup() {
  if [[ -n "$container_id" ]]; then
    docker logs "$container_id" || true
    docker rm -f "$container_id" >/dev/null
  fi
}
trap cleanup EXIT

check_endpoint() {
  local port="$1"
  local body
  for attempt in {1..30}; do
    if body=$(curl --fail --silent --max-time 2 "http://127.0.0.1:$port/health") &&
       [[ "$body" == "Сервер работает" ]]; then
      return 0
    fi
    sleep 1
  done
  echo "Health check failed on port $port" >&2
  return 1
}

# Check both the packaged default and the environment override.
for port in 8081 9090; do
  options=(--platform "$platform" -p "127.0.0.1::$port")
  if [[ "$port" == 9090 ]]; then
    options+=(-e PORT=9090)
  fi
  container_id=$(docker run -d "${options[@]}" "$image")
  address=$(docker port "$container_id" "$port/tcp")
  check_endpoint "${address##*:}"
  url="http://$address/convert"
  [[ $(curl -sS --max-time 5 -o /dev/null -w '%{http_code}' "$url?celsius=bad") == 400 ]]
  [[ $(curl -fsS --max-time 5 "$url?celsius=36.6") == 97.88 ]]
  echo "PASS $platform PORT=$port: health, invalid input 400, 36.6 C = 97.88 F"
  cleanup
  container_id=""
done
