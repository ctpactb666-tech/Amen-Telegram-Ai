#!/usr/bin/env bash
set -euo pipefail
if [[ -z "$AMEN_SIGNING_BASE64" && -z "$AMEN_SIGNING_STORE_PASSWORD" && -z "$AMEN_SIGNING_ALIAS" && -z "$AMEN_SIGNING_KEY_PASSWORD" && -z "$AMEN_SIGNING_CERT_SHA256" ]]; then
 echo "TEST BUILD: ephemeral debug certificate; not suitable for guaranteed updates."
 exit 0
fi
: "${AMEN_SIGNING_BASE64:?missing keystore}"
: "${AMEN_SIGNING_STORE_PASSWORD:?missing store password}"
: "${AMEN_SIGNING_ALIAS:?missing alias}"
: "${AMEN_SIGNING_KEY_PASSWORD:?missing key password}"
[[ "$AMEN_SIGNING_CERT_SHA256" =~ ^[a-f0-9]{64}$ ]] || { echo "Expected lowercase SHA256 certificate fingerprint required"; exit 1; }
umask 077
store="$RUNNER_TEMP/amen-persistent.keystore"
printf '%s' "$AMEN_SIGNING_BASE64" | base64 -d > "$store"
{
 echo "AMEN_SIGNING_PATH=$store"
 echo "AMEN_SIGNING_STORE_PASSWORD=$AMEN_SIGNING_STORE_PASSWORD"
 echo "AMEN_SIGNING_ALIAS=$AMEN_SIGNING_ALIAS"
 echo "AMEN_SIGNING_KEY_PASSWORD=$AMEN_SIGNING_KEY_PASSWORD"
 echo "AMEN_SIGNING_CERT_SHA256=$AMEN_SIGNING_CERT_SHA256"
} >> "$GITHUB_ENV"
