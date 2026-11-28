#!/usr/bin/env python3
"""Check arm64 TDLib ELF without loading it or using Telegram credentials."""
import argparse
import hashlib
import pathlib
import struct
import subprocess

def verify(path, readelf):
    with path.open("rb") as f:
        header = f.read(64)
        if len(header) != 64 or header[:6] != b"\x7fELF\x02\x01":
            raise ValueError("Expected little-endian ELF64")
        kind, machine = struct.unpack_from("<HH", header, 16)
        if kind != 3 or machine != 183:
            raise ValueError("Expected AArch64 shared object")
        phoff = struct.unpack_from("<Q", header, 32)[0]
        phentsize, phnum = struct.unpack_from("<HH", header, 54)
        if phentsize != 56 or not 0 < phnum <= 1024:
            raise ValueError("Invalid program headers")
        f.seek(phoff)
        loads = 0
        for _ in range(phnum):
            fields = struct.unpack("<IIQQQQQQ", f.read(56))
            p_type, _, offset, vaddr, _, filesz, _, align = fields
            if p_type == 1:
                loads += 1
                if align < 16384 or offset % 16384 != vaddr % 16384:
                    raise ValueError("PT_LOAD is not 16 KiB aligned")
                if offset + filesz > path.stat().st_size:
                    raise ValueError("Truncated PT_LOAD")
        if not loads:
            raise ValueError("No PT_LOAD segments")
    symbols = subprocess.check_output([readelf, "--dyn-syms", "--wide", str(path)], text=True)
    defined = {line.split()[-1].split("@")[0] for line in symbols.splitlines()
               if len(line.split()) >= 8 and line.split()[6] != "UND"}
    for symbol in ("td_create_client_id", "td_send", "td_receive", "td_execute"):
        if symbol not in defined:
            raise ValueError("Missing exported symbol: " + symbol)
    dynamic = subprocess.check_output([readelf, "-d", str(path)], text=True)
    for line in dynamic.splitlines():
        if "(NEEDED)" in line:
            dep = line.split("[", 1)[-1].split("]", 1)[0]
            if dep not in {"libc.so", "libm.so", "libdl.so", "liblog.so", "libz.so", "libandroid.so"}:
                raise ValueError("Unexpected shared dependency: " + dep + "; build with static OpenSSL and C++ runtime")
    digest = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()

if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("library", type=pathlib.Path)
    p.add_argument("--readelf", default="readelf")
    args = p.parse_args()
    try:
        print(verify(args.library, args.readelf))
    except (OSError, ValueError, struct.error, subprocess.CalledProcessError) as e:
        p.exit(1, "TDLib validation failed: " + str(e) + "\n")
