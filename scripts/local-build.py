#!/usr/bin/env python3
"""Local preflight and optional debug build. Never downloads tools or runs CI."""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import zipfile
from elf_alignment import check_elf

ROOT = Path(__file__).resolve().parents[1]
NDK = "28.2.13676358"
CMAKE = "3.22.1"
TOOLS = "35.0.0"
def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--full", action="store_true", help="Require TDLib and GGUF sources")
    parser.add_argument("--build", action="store_true", help="Run unit tests, lint, debug assembly and APK verification")
    parser.add_argument("--test-signing", action="store_true", help="Explicitly allow temporary debug signature for Full tests; paid sales disabled")
    args = parser.parse_args()
    if args.test_signing and not (args.full and args.build):
        parser.error("--test-signing requires --full --build")
    if args.test_signing:
        if any(os.environ.get(k) for k in ("AMEN_SIGNING_PATH", "AMEN_SIGNING_STORE_PASSWORD", "AMEN_SIGNING_ALIAS", "AMEN_SIGNING_KEY_PASSWORD", "AMEN_SIGNING_CERT_SHA256")):
            parser.error("Test signing must not use permanent signing configuration")
        print("FULL TEST BUILD: temporary debug signature, paid sales disabled; updates not guaranteed.")
    errors = []
    def check(ok, label):
        print(("OK   " if ok else "MISS ") + label)
        if not ok:
            errors.append(label)
    sdk_value = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
    sdk = Path(sdk_value).expanduser() if sdk_value else None
    java = shutil.which("java")
    gradle = shutil.which("gradle")
    def version(cmd):
        if not cmd:
            return ""
        try:
            p = subprocess.run([cmd, "-version" if cmd == java else "--version"], capture_output=True, text=True, timeout=30, cwd=ROOT)
            return p.stdout + p.stderr if p.returncode == 0 else ""
        except (OSError, subprocess.TimeoutExpired):
            return ""
    check(bool(re.search(r'version "17(?:[.\-"]|$)', version(java))), "JDK 17")
    check(bool(re.search(r"Gradle 8\.9(?:\s|$)", version(gradle))), "Gradle 8.9")
    check(sdk is not None and sdk.is_dir(), "ANDROID_SDK_ROOT / ANDROID_HOME")
    build_tools = sdk / "build-tools" / TOOLS if sdk else None
    check(sdk is not None and (sdk / "platforms/android-35/android.jar").is_file(), "Android SDK platform 35")
    check(build_tools is not None and build_tools.is_dir(), "Android build-tools 35.0.0")
    if args.full:
        if args.build and not args.test_signing:
            check(all(os.environ.get(k) for k in ("AMEN_SIGNING_PATH", "AMEN_SIGNING_STORE_PASSWORD", "AMEN_SIGNING_ALIAS", "AMEN_SIGNING_KEY_PASSWORD")), "Permanent signing configuration")
        check(sdk is not None and (sdk / "platforms/android-34/android.jar").is_file(), "Android SDK platform 34")
        check(sdk is not None and (sdk / "ndk" / NDK / "source.properties").is_file(), "NDK r28c")
        check(sdk is not None and (sdk / "cmake" / CMAKE).is_dir(), "CMake 3.22.1")
        check((ROOT / "app/src/main/jniLibs/arm64-v8a/libtdjson.so").is_file(), "Native TDLib (docs/TDLIB.md)")
        check((ROOT / "app/src/main/cpp/llama.cpp/CMakeLists.txt").is_file(), "llama.cpp (docs/GGUF.md)")
    if errors:
        print("\nPreflight blocked: " + ", ".join(errors))
        return 2
    if not args.build:
        print("\nPreflight passed; no compilation requested.")
        return 0
    flags = ["-PamenTdlib=true", "-PamenGguf=true"] if args.full else []
    if args.test_signing:
        flags.append("-PamenRootSales=false")
    subprocess.run([gradle, "--no-daemon", *flags, ":app:testDebugUnitTest", ":app:lintDebug", ":app:assembleDebug"], cwd=ROOT, check=True)
    apk = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
    if not apk.is_file():
        raise RuntimeError("APK not produced")
    with zipfile.ZipFile(apk) as z:
        native = [n for n in z.namelist() if n.startswith("lib/") and n.endswith(".so")]
        if not native or any(not n.startswith("lib/arm64-v8a/") for n in native):
            raise RuntimeError("Unexpected APK native ABI")
        for name in native:
            try:
                count = check_elf(z.read(name))
                print("ELF OK:", name, "(" + str(count) + " LOAD segments)")
            except ValueError as e:
                raise RuntimeError(name + ": " + str(e)) from e
        if args.full:
            expected = {"lib/arm64-v8a/" + n for n in ("libtdjson.so", "libamen_td.so", "libamen_gguf.so")}
            if not expected.issubset(native):
                raise RuntimeError("Missing native libraries: " + str(expected - set(native)))
    suffix = ".exe" if os.name == "nt" else ""
    signer = build_tools / ("apksigner.bat" if os.name == "nt" else "apksigner")
    subprocess.run([str(signer), "verify", "--verbose", str(apk)], check=True)
    if args.full and not args.test_signing:
        pinned = (ROOT / "signing/certificate-sha256.txt").read_text().strip()
        result = subprocess.run([str(signer), "verify", "--print-certs", str(apk)], capture_output=True, text=True, check=True)
        certs = re.findall(r"^Signer #\d+ certificate SHA-256 digest:\s*([a-f0-9]{64})\s*$", result.stdout, re.M)
        if certs != [pinned]:
            raise RuntimeError("Full APK signing certificate differs from pinned permanent certificate")
    subprocess.run([str(build_tools / ("zipalign" + suffix)), "-c", "-P", "16", "-v", "4", str(apk)], check=True)
    print("Debug APK:", apk)
    print("APK signature, ZIP and ELF alignment verified; live Telegram/model functionality remains untested.")
    return 0

if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, RuntimeError, subprocess.CalledProcessError, zipfile.BadZipFile) as e:
        print("Build/verification failed:", e, file=sys.stderr)
        sys.exit(1)
