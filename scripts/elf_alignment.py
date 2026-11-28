#!/usr/bin/env python3
"""Check ELF64 little-endian AArch64 shared libraries for 16 KiB compatibility."""
import struct

PAGE = 16384

def check_elf(data):
    if len(data) < 64 or data[:6] != b"\x7fELF\x02\x01":
        raise ValueError("not a little-endian ELF64 file")
    kind, machine, version = struct.unpack_from("<HHI", data, 16)
    if kind != 3 or machine != 183 or version != 1 or data[6] != 1:
        raise ValueError("not an AArch64 shared object")
    phoff = struct.unpack_from("<Q", data, 32)[0]
    ehsize, phentsize, phnum = struct.unpack_from("<HHH", data, 52)
    if ehsize != 64 or phentsize != 56 or not 1 <= phnum <= 4096 or phoff < 64 or phoff + phentsize * phnum > len(data):
        raise ValueError("invalid ELF program header table")
    loads = 0
    for i in range(phnum):
        typ, flags, offset, vaddr, paddr, filesz, memsz, align = struct.unpack_from("<IIQQQQQQ", data, phoff + i * phentsize)
        if typ != 1:
            continue
        loads += 1
        if align < PAGE or align & (align - 1):
            raise ValueError("PT_LOAD alignment below 16 KiB or not a power of two")
        if offset % PAGE != vaddr % PAGE or offset % align != vaddr % align:
            raise ValueError("PT_LOAD file and virtual offsets are incongruent")
        if filesz > memsz or offset + filesz > len(data):
            raise ValueError("PT_LOAD exceeds file bounds")
    if not loads:
        raise ValueError("no PT_LOAD segments")
    return loads
