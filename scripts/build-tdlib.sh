#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
NDK="${AMEN_NDK_VERSION:-28.2.13676358}"
REV="${1:-}"
SSL="${2:-}"
[[ "$REV" =~ ^[0-9a-f]{40}$ && "$SSL" =~ ^openssl-3\.[0-9]+\.[0-9]+$ ]] || { echo "Usage: bash scripts/build-tdlib.sh <official 40-character TDLib commit> <OpenSSL 3 release tag>" >&2; exit 2; }
[[ -n "$SDK" && -d "$SDK/ndk/$NDK" && -d "$SDK/cmake/3.22.1" && -d "$SDK/platforms/android-34" ]] || { echo "Install NDK $NDK, CMake 3.22.1, Android platform 34; set ANDROID_SDK_ROOT." >&2; exit 2; }
SDK="$(cd "$SDK" && pwd)"
for cmd in git python3 java gperf perl php; do command -v "$cmd" >/dev/null || { echo "Missing $cmd" >&2; exit 2; }; done
WORK="$(mktemp -d "${TMPDIR:-/tmp}/amen-tdlib.XXXXXXXX")"
trap 'rm -rf "$WORK"' EXIT
git init -q "$WORK/td"
git -C "$WORK/td" remote add origin https://github.com/tdlib/td.git
git -C "$WORK/td" fetch --depth 1 origin "$REV"
git -C "$WORK/td" checkout --detach FETCH_HEAD
[[ "$(git -C "$WORK/td" rev-parse HEAD)" == "$REV" ]]
cd "$WORK/td/example/android"
bash ./check-environment.sh
bash ./build-openssl.sh "$SDK" "$NDK" "$WORK/openssl" "$SSL"
bash ./build-tdlib.sh "$SDK" "$NDK" "$WORK/openssl" c++_static JSON 28 arm64-v8a
LIB="$PWD/tdlib/libs/arm64-v8a/libtdjson.so"
READELF="$(find "$SDK/ndk/$NDK/toolchains/llvm/prebuilt" -path "*/bin/llvm-readelf" -print -quit)"
[[ -n "$READELF" ]]
HASH="$(python3 "$ROOT/scripts/verify-tdlib.py" "$LIB" --readelf "$READELF")"
DEST="$ROOT/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$DEST"
cp "$LIB" "$DEST/libtdjson.so.tmp"
mv "$DEST/libtdjson.so.tmp" "$DEST/libtdjson.so"
printf "tdlib_commit=%s\nopenssl_tag=%s\nndk=%s\nsha256=%s\n" "$REV" "$SSL" "$NDK" "$HASH" > "$DEST/tdlib-build-info.txt"
echo "Validated: $DEST/libtdjson.so ($HASH)"
echo "Next: gradle -PamenTdlib=true :app:assembleDebug"
