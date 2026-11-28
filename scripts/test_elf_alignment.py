#!/usr/bin/env python3
import struct
import unittest
from elf_alignment import check_elf

def make_elf(align=16384, machine=183, offset=0, vaddr=0, size=120, typ=1):
    b = bytearray(120)
    b[:7] = b"\x7fELF\x02\x01\x01"
    struct.pack_into("<HHI", b, 16, 3, machine, 1)
    struct.pack_into("<Q", b, 32, 64)
    struct.pack_into("<HHH", b, 52, 64, 56, 1)
    struct.pack_into("<IIQQQQQQ", b, 64, typ, 5, offset, vaddr, 0, size, size, align)
    return bytes(b)

class ElfTests(unittest.TestCase):
    def test_valid(self):
        self.assertEqual(check_elf(make_elf()), 1)
    def test_4k(self):
        with self.assertRaises(ValueError): check_elf(make_elf(align=4096))
    def test_wrong_abi(self):
        with self.assertRaises(ValueError): check_elf(make_elf(machine=62))
    def test_incongruent(self):
        with self.assertRaises(ValueError): check_elf(make_elf(vaddr=4096))
    def test_truncated(self):
        with self.assertRaises(ValueError): check_elf(make_elf()[:100])
    def test_invalid_load_size(self):
        with self.assertRaises(ValueError): check_elf(make_elf(size=1000))
    def test_no_load(self):
        with self.assertRaises(ValueError): check_elf(make_elf(typ=4))
    def test_bad_alignment(self):
        with self.assertRaises(ValueError): check_elf(make_elf(align=24576))

if __name__ == "__main__":
    unittest.main()
