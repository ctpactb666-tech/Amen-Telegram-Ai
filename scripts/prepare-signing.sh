#!/usr/bin/env bash
set -euo pipefail
AMEN_SIGNING_CERT_SHA256=$(tr -d '\r\n' < signing/certificate-sha256.txt)
if [[ -z "${AMEN_SIGNING_BASE64:-}" ]]; then
 echo "::error::Permanent signing key is not configured. Add AMEN_SIGNING_BASE64 and signing credentials to GitHub Actions secrets. No temporary APK will be produced."
 exit 1
fi
: "${AMEN_SIGNING_BASE64:?missing keystore}"
: "${AMEN_SIGNING_STORE_PASSWORD:?missing store password}"
: "${AMEN_SIGNING_ALIAS:?missing alias}"
: "${AMEN_SIGNING_KEY_PASSWORD:?missing key password}"
[[ "$AMEN_SIGNING_CERT_SHA256" =~ ^[a-f0-9]{64}$ ]] || { echo "Expected lowercase SHA256 certificate fingerprint required"; exit 1; }
umask 077
store="$RUNNER_TEMP/amen-persistent.keystore"
printf '%s' "$AMEN_SIGNING_BASE64" | base64 -d > "$store"
actual=$(keytool -exportcert -keystore "$store" -alias "$AMEN_SIGNING_ALIAS" -storepass:env AMEN_SIGNING_STORE_PASSWORD | sha256sum | cut -d' ' -f1)
[[ "$actual" == "$AMEN_SIGNING_CERT_SHA256" ]] || { echo "::error::Signing keystore does not match the pinned certificate"; exit 1; }
{
 echo "AMEN_SIGNING_PATH=$store"
 echo "AMEN_SIGNING_STORE_PASSWORD=$AMEN_SIGNING_STORE_PASSWORD"
 echo "AMEN_SIGNING_ALIAS=$AMEN_SIGNING_ALIAS"
 echo "AMEN_SIGNING_KEY_PASSWORD=$AMEN_SIGNING_KEY_PASSWORD"
 echo "AMEN_SIGNING_CERT_SHA256=$AMEN_SIGNING_CERT_SHA256"
} >> "$GITHUB_ENV"
